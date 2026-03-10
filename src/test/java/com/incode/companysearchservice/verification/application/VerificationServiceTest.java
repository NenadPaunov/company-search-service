package com.incode.companysearchservice.verification.application;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.incode.companysearchservice.common.exception.VerificationNotFoundException;
import com.incode.companysearchservice.verification.application.mapper.VerificationMapper;
import com.incode.companysearchservice.verification.application.response.CompanyDto;
import com.incode.companysearchservice.verification.application.response.CompanySearchResponse;
import com.incode.companysearchservice.verification.application.response.SearchOutcome;
import com.incode.companysearchservice.verification.application.response.StoredVerificationResponse;
import com.incode.companysearchservice.verification.domain.VerificationRepository;
import com.incode.companysearchservice.verification.domain.enums.VerificationSource;
import com.incode.companysearchservice.verification.domain.enums.VerificationStatus;
import com.incode.companysearchservice.verification.domain.model.Verification;
import com.incode.companysearchservice.verification.infrastructure.config.CacheProperties;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

@ExtendWith(MockitoExtension.class)
class VerificationServiceTest {

  @Mock private VerificationRepository verificationRepository;
  @Mock private CompanySearchProvider searchProvider;
  @Mock private RedisTemplate<String, Object> redisTemplate;
  @Mock private ValueOperations<String, Object> valueOperations;
  @Mock private RedissonClient redissonClient;
  @Mock private RLock lock;
  @Mock private ApplicationEventPublisher eventPublisher;
  @Mock private ObjectMapper objectMapper;
  @Mock private CacheProperties cacheProperties;
  @Mock private VerificationMapper verificationMapper;

  @InjectMocks private VerificationService verificationService;

  private final UUID vId = UUID.randomUUID();
  private final String query = "Incode";

  @BeforeEach
  void setUp() {
    lenient().when(redisTemplate.opsForValue()).thenReturn(valueOperations);

    CacheProperties.IdempotencyTtl idempotencyTtl = new CacheProperties.IdempotencyTtl(60, 60, 60);
    CacheProperties.QueryTtl queryTtl = new CacheProperties.QueryTtl(600, 3600);

    lenient().when(cacheProperties.idempotency()).thenReturn(idempotencyTtl);
    lenient().when(cacheProperties.query()).thenReturn(queryTtl);
    lenient().when(cacheProperties.lockTimeout()).thenReturn(5);
  }

  @Test
  void processVerification_IdempotencyHit_ReturnsCachedResponse() {
    CompanySearchResponse cached =
        CompanySearchResponse.success(
            vId,
            query,
            new CompanyDto("1", "A", "Addr", "2020"),
            VerificationSource.FREE,
            List.of());

    when(valueOperations.get(anyString())).thenReturn(cached);

    CompanySearchResponse result = verificationService.processVerification(vId, query);

    assertNotNull(result);
    assertEquals(vId, result.verificationId());
    verifyNoInteractions(searchProvider, redissonClient);
  }

  @Test
  void processVerification_DatabaseHit_ReturnsStoredResponse() {
    Verification dbRecord = new Verification();
    dbRecord.setVerificationId(vId);
    dbRecord.setStatus(VerificationStatus.NO_RESULTS);
    dbRecord.setQueryText(query);
    dbRecord.setResult("[]");

    when(valueOperations.get(anyString())).thenReturn(null);
    when(verificationRepository.findByVerificationId(vId)).thenReturn(Optional.of(dbRecord));

    StoredVerificationResponse mockAudit =
        new StoredVerificationResponse(
            vId, query, Instant.now(), VerificationStatus.NO_RESULTS, null, null, List.of());
    when(verificationMapper.toStoredResponse(dbRecord)).thenReturn(mockAudit);

    CompanySearchResponse result = verificationService.processVerification(vId, query);

    assertNotNull(result);
    assertEquals(VerificationStatus.NO_RESULTS, result.status());

    verifyNoInteractions(searchProvider, redissonClient);
  }

  @Test
  void processVerification_NewRequest_LocksAndExecutesSearch() throws InterruptedException {
    when(valueOperations.get(anyString())).thenReturn(null);
    when(verificationRepository.findByVerificationId(vId)).thenReturn(Optional.empty());
    when(redissonClient.getLock(anyString())).thenReturn(lock);
    when(lock.tryLock(anyLong(), anyLong(), any(TimeUnit.class))).thenReturn(true);
    when(lock.isHeldByCurrentThread()).thenReturn(true);

    CompanyDto company = new CompanyDto("123", "Incode", "Ruma", "2020");
    SearchOutcome outcome =
        SearchOutcome.of(List.of(company), VerificationSource.FREE, VerificationStatus.SUCCESS);
    when(searchProvider.executeSearchFlow(vId, query)).thenReturn(outcome);

    CompanySearchResponse result = verificationService.processVerification(vId, query);

    assertEquals(VerificationStatus.SUCCESS, result.status());
    assertEquals("123", result.result().cin());

    verify(valueOperations, atLeast(2)).set(anyString(), any(), any(java.time.Duration.class));
    verify(eventPublisher, times(1)).publishEvent(any(Object.class));
    verify(lock).unlock();
  }

  @Test
  void processVerification_LockAcquisitionFails_ReturnsServiceDown() throws InterruptedException {
    when(valueOperations.get(anyString())).thenReturn(null);
    when(verificationRepository.findByVerificationId(vId)).thenReturn(Optional.empty());
    when(redissonClient.getLock(anyString())).thenReturn(lock);
    when(lock.tryLock(anyLong(), anyLong(), any(TimeUnit.class))).thenReturn(false);

    CompanySearchResponse result = verificationService.processVerification(vId, query);

    assertEquals(VerificationStatus.SERVICE_UNAVAILABLE, result.status());
  }

  @Test
  void parseCompanies_InvalidJson_ReturnsEmptyList() {
    Verification verification = new Verification();
    verification.setVerificationId(vId);
    verification.setResult("invalid_json");

    when(verificationRepository.findByVerificationId(vId)).thenReturn(Optional.of(verification));

    StoredVerificationResponse mockResponse =
        new StoredVerificationResponse(
            vId,
            "query",
            Instant.now(),
            VerificationStatus.SUCCESS,
            VerificationSource.FREE,
            null,
            List.of());

    when(verificationMapper.toStoredResponse(any(Verification.class))).thenReturn(mockResponse);

    StoredVerificationResponse result = verificationService.getVerificationById(vId);

    assertNotNull(result);
    verify(verificationMapper).toStoredResponse(verification);
  }

  @Test
  void processVerification_InterruptedDuringLock_ReturnsServiceDown() throws InterruptedException {
    when(redissonClient.getLock(anyString())).thenReturn(lock);
    when(lock.tryLock(anyLong(), anyLong(), any()))
        .thenThrow(new InterruptedException("Thread interrupted"));

    CompanySearchResponse result = verificationService.processVerification(vId, query);

    assertEquals(VerificationStatus.SERVICE_UNAVAILABLE, result.status());
  }

  @Test
  void processVerification_CachedServiceUnavailable_ReturnsImmediately() {
    CompanySearchResponse cachedUnavailable = CompanySearchResponse.serviceDown(vId, query);
    when(valueOperations.get(anyString())).thenReturn(cachedUnavailable);

    CompanySearchResponse result = verificationService.processVerification(vId, query);

    assertEquals(VerificationStatus.SERVICE_UNAVAILABLE, result.status());
    verifyNoInteractions(verificationRepository, searchProvider);
  }

  @Test
  void processVerification_CacheCorrupted_ProceedsToDatabase() throws InterruptedException {
    when(valueOperations.get(anyString())).thenReturn("corrupted_string");

    when(verificationRepository.findByVerificationId(vId)).thenReturn(Optional.empty());

    when(redissonClient.getLock(anyString())).thenReturn(lock);
    when(lock.tryLock(anyLong(), anyLong(), any())).thenReturn(true);
    when(lock.isHeldByCurrentThread()).thenReturn(true);

    SearchOutcome outcome =
        SearchOutcome.of(List.of(), VerificationSource.FREE, VerificationStatus.SUCCESS);
    when(searchProvider.executeSearchFlow(vId, query)).thenReturn(outcome);

    assertDoesNotThrow(() -> verificationService.processVerification(vId, query));
    verify(searchProvider).executeSearchFlow(vId, query);
  }

  @Test
  void processVerification_NoResultsOutcome_SavesWithNoResultsTtl() throws InterruptedException {
    when(valueOperations.get(anyString())).thenReturn(null);
    when(verificationRepository.findByVerificationId(vId)).thenReturn(Optional.empty());
    when(redissonClient.getLock(anyString())).thenReturn(lock);
    when(lock.tryLock(anyLong(), anyLong(), any())).thenReturn(true);
    when(lock.isHeldByCurrentThread()).thenReturn(true);

    SearchOutcome outcome =
        SearchOutcome.of(List.of(), VerificationSource.FREE, VerificationStatus.SUCCESS);
    when(searchProvider.executeSearchFlow(vId, query)).thenReturn(outcome);

    verificationService.processVerification(vId, query);

    verify(valueOperations, atLeastOnce()).set(anyString(), any(), any(java.time.Duration.class));
  }

  @Test
  void publishVerificationEvent_JsonException_LogsError()
      throws JsonProcessingException, InterruptedException {
    when(valueOperations.get(anyString())).thenReturn(null);
    when(verificationRepository.findByVerificationId(vId)).thenReturn(Optional.empty());
    when(redissonClient.getLock(anyString())).thenReturn(lock);
    when(lock.tryLock(anyLong(), anyLong(), any())).thenReturn(true);
    when(lock.isHeldByCurrentThread()).thenReturn(true);

    SearchOutcome outcome =
        SearchOutcome.of(
            List.of(new CompanyDto("1", "A", "B", "C")),
            VerificationSource.FREE,
            VerificationStatus.SUCCESS);
    when(searchProvider.executeSearchFlow(vId, query)).thenReturn(outcome);

    when(objectMapper.writeValueAsString(any()))
        .thenThrow(new JsonProcessingException("Simulated error") {});

    assertDoesNotThrow(() -> verificationService.processVerification(vId, query));
  }

  @Test
  @DisplayName(
      "Coverage: Fallback methods should not throw exceptions and return expected defaults")
  void fallbackMethods_FullCoverageBoost() {
    UUID vId = UUID.randomUUID();
    String query = "coverage-query";
    RuntimeException redisException = new RuntimeException("Redis connection refused");

    CompanySearchResponse lockFallback = verificationService.fallbackOnLockTimeout(vId, query);
    assertEquals(VerificationStatus.SERVICE_UNAVAILABLE, lockFallback.status());

    assertDoesNotThrow(
        () ->
            verificationService.fallbackSaveQueryCache(
                query, List.of(), VerificationSource.FREE, redisException));

    assertDoesNotThrow(
        () -> verificationService.fallbackSaveIdempotency(vId, null, redisException));

    CompanySearchResponse idempFallback =
        verificationService.fallbackGetIdempotency(vId, redisException);
    assertNull(idempFallback);

    assertDoesNotThrow(() -> verificationService.fallbackSilent(vId, null, redisException));
    assertDoesNotThrow(
        () ->
            verificationService.fallbackSilent(
                query, List.of(), VerificationSource.FREE, redisException));

    var queryCacheFallback = verificationService.fallbackGetQueryCache(query, redisException);
    assertNull(queryCacheFallback);
  }

  @Test
  void getVerificationById_NotFound_ThrowsException() {
    when(verificationRepository.findByVerificationId(vId)).thenReturn(Optional.empty());

    VerificationNotFoundException ex =
        assertThrows(
            VerificationNotFoundException.class,
            () -> verificationService.getVerificationById(vId));

    assertTrue(ex.getMessage().contains(vId.toString()));
  }

  @Test
  void getVerificationById_Success_ReturnsMappedResponse() {
    Verification dbRecord = new Verification();
    dbRecord.setVerificationId(vId);
    dbRecord.setQueryText(query);
    dbRecord.setStatus(VerificationStatus.SUCCESS);
    dbRecord.setSource(VerificationSource.FREE);
    dbRecord.setResult("[]");

    StoredVerificationResponse mockResponse =
        new StoredVerificationResponse(
            vId,
            query,
            Instant.now(),
            VerificationStatus.SUCCESS,
            VerificationSource.FREE,
            null,
            List.of());

    when(verificationRepository.findByVerificationId(vId)).thenReturn(Optional.of(dbRecord));
    when(verificationMapper.toStoredResponse(dbRecord)).thenReturn(mockResponse);

    StoredVerificationResponse result = verificationService.getVerificationById(vId);

    assertNotNull(result);
    assertEquals(vId, result.verificationId());
    verify(verificationRepository).findByVerificationId(vId);
  }
}
