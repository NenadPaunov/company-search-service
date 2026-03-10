package com.incode.companysearchservice.verification.application;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.incode.companysearchservice.common.exception.VerificationNotFoundException;
import com.incode.companysearchservice.verification.application.event.VerificationCompletedEvent;
import com.incode.companysearchservice.verification.application.mapper.VerificationMapper;
import com.incode.companysearchservice.verification.application.response.CompanyDto;
import com.incode.companysearchservice.verification.application.response.CompanySearchResponse;
import com.incode.companysearchservice.verification.application.response.SearchOutcome;
import com.incode.companysearchservice.verification.application.response.StoredVerificationResponse;
import com.incode.companysearchservice.verification.domain.VerificationRepository;
import com.incode.companysearchservice.verification.domain.enums.VerificationSource;
import com.incode.companysearchservice.verification.infrastructure.config.CacheProperties;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class VerificationService {

  private final VerificationRepository verificationRepository;
  private final CompanySearchProvider searchProvider;
  private final RedisTemplate<String, Object> redisTemplate;
  private final RedissonClient redissonClient;
  private final ApplicationEventPublisher eventPublisher;
  private final ObjectMapper objectMapper;
  private final CacheProperties cacheProperties;
  private final VerificationMapper verificationMapper;

  private static final String IDEMPOTENCY_KEY_PREFIX = "verification:";
  private static final String CACHE_KEY_PREFIX = "company:search:";
  private static final String LOCK_KEY_PREFIX = "lock:verification:";

  public StoredVerificationResponse getVerificationById(UUID verificationId) {
    log.info("[{}] GET - Fetching stored verification from database", verificationId);

    return verificationRepository
        .findByVerificationId(verificationId)
        .map(verificationMapper::toStoredResponse)
        .orElseThrow(
            () -> new VerificationNotFoundException("Verification not found: " + verificationId));
  }

  public CompanySearchResponse processVerification(UUID verificationId, String query) {
    CompanySearchResponse existing = checkExisting(verificationId);
    if (existing != null) return existing;

    CachedQueryResult cached = getQueryCache(query);
    if (cached != null) {
      log.info("[{}] Query cache HIT for: {}", verificationId, query);
      CompanySearchResponse response = buildResponseFromCache(verificationId, query, cached);
      saveIdempotencyCache(verificationId, response);
      return response;
    }

    RLock lock = redissonClient.getLock(LOCK_KEY_PREFIX + verificationId);
    try {
      if (lock.tryLock(2, cacheProperties.lockTimeout(), TimeUnit.SECONDS)) {
        try {
          existing = checkExisting(verificationId);
          if (existing != null) return existing;

          cached = getQueryCache(query);
          if (cached != null) {
            CompanySearchResponse response = buildResponseFromCache(verificationId, query, cached);
            saveIdempotencyCache(verificationId, response);
            return response;
          }

          SearchOutcome outcome = searchProvider.executeSearchFlow(verificationId, query);
          CompanySearchResponse response = buildResponse(verificationId, query, outcome);

          if (outcome.hasCompanies()) {
            saveQueryCache(query, outcome.companies(), outcome.source());
          }

          saveIdempotencyCache(verificationId, response);
          publishVerificationEvent(verificationId, query, response, outcome);

          return response;
        } finally {
          if (lock.isHeldByCurrentThread()) lock.unlock();
        }
      }
      return fallbackOnLockTimeout(verificationId, query);
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      return CompanySearchResponse.serviceDown(verificationId, query);
    }
  }

  @CircuitBreaker(name = "redis", fallbackMethod = "fallbackGetQueryCache")
  private CachedQueryResult getQueryCache(String query) {
    String key = CACHE_KEY_PREFIX + query.toLowerCase();
    try {
      Object cached = redisTemplate.opsForValue().get(key);
      if (cached == null) return null;
      return objectMapper.convertValue(cached, CachedQueryResult.class);
    } catch (Exception e) {
      log.warn("Error reading query cache: {}", e.getMessage());
      return null;
    }
  }

  private CompanySearchResponse buildResponseFromCache(
      UUID vId, String query, CachedQueryResult cached) {
    List<CompanyDto> results = cached.companies();
    CompanyDto first = results.isEmpty() ? null : results.getFirst();

    return CompanySearchResponse.success(
        vId,
        query,
        first,
        cached.source(),
        results.size() > 1 ? results.subList(1, results.size()) : List.of());
  }

  private CompanySearchResponse checkExisting(UUID verificationId) {
    CompanySearchResponse cached = getIdempotencyCache(verificationId);
    if (cached != null) return cached;

    return verificationRepository
        .findByVerificationId(verificationId)
        .map(verificationMapper::toStoredResponse)
        .map(this::convertToSearchResponse)
        .orElse(null);
  }

  private CompanySearchResponse convertToSearchResponse(StoredVerificationResponse audit) {
    return switch (audit.status()) {
      case SUCCESS ->
          CompanySearchResponse.success(
              audit.verificationId(),
              audit.queryText(),
              audit.result(),
              audit.source(),
              audit.otherResults());
      case NO_RESULTS -> CompanySearchResponse.noResults(audit.verificationId(), audit.queryText());
      case SERVICE_UNAVAILABLE ->
          CompanySearchResponse.serviceDown(audit.verificationId(), audit.queryText());
    };
  }

  CompanySearchResponse fallbackOnLockTimeout(UUID verificationId, String query) {
    log.warn("Lock acquisition timeout. Checking cache one last time.");

    CompanySearchResponse cached = getIdempotencyCache(verificationId);
    if (cached != null) {
      return cached;
    }
    return CompanySearchResponse.serviceDown(verificationId, query);
  }

  @CircuitBreaker(name = "redis", fallbackMethod = "fallbackSaveIdempotency")
  void saveIdempotencyCache(UUID verificationId, CompanySearchResponse response) {
    Duration ttl =
        switch (response.status()) {
          case SUCCESS -> Duration.ofSeconds(cacheProperties.idempotency().success());
          case NO_RESULTS -> Duration.ofSeconds(cacheProperties.idempotency().noResults());
          case SERVICE_UNAVAILABLE ->
              Duration.ofSeconds(cacheProperties.idempotency().serviceUnavailable());
        };

    redisTemplate.opsForValue().set(IDEMPOTENCY_KEY_PREFIX + verificationId, response, ttl);
  }

  @CircuitBreaker(name = "redis", fallbackMethod = "fallbackGetIdempotency")
  private CompanySearchResponse getIdempotencyCache(UUID verificationId) {
    String key = IDEMPOTENCY_KEY_PREFIX + verificationId;
    try {
      Object cached = redisTemplate.opsForValue().get(key);
      if (cached instanceof CompanySearchResponse response) {
        log.debug("Idempotency cache HIT");
        return response;
      }
    } catch (Exception e) {
      log.warn("Error reading from Redis: {}", e.getMessage());
    }
    return null;
  }

  @CircuitBreaker(name = "redis", fallbackMethod = "fallbackSaveQueryCache")
  private void saveQueryCache(String query, List<CompanyDto> data, VerificationSource source) {
    long seconds =
        (source == VerificationSource.FREE)
            ? cacheProperties.query().freeResults()
            : cacheProperties.query().premiumResults();

    CachedQueryResult toCache = new CachedQueryResult(data, source);
    redisTemplate
        .opsForValue()
        .set(CACHE_KEY_PREFIX + query.toLowerCase(), toCache, Duration.ofSeconds(seconds));
  }

  private CompanySearchResponse buildResponse(
      UUID verificationId, String query, SearchOutcome outcome) {
    if (outcome.isServiceDown()) {
      return CompanySearchResponse.serviceDown(verificationId, query);
    }

    if (outcome.hasCompanies()) {
      List<CompanyDto> results = outcome.companies();
      return CompanySearchResponse.success(
          verificationId,
          query,
          results.getFirst(),
          outcome.source(),
          results.size() > 1 ? results.subList(1, results.size()) : List.of());
    }

    return CompanySearchResponse.noResults(verificationId, query);
  }

  private void publishVerificationEvent(
      UUID vId, String q, CompanySearchResponse res, SearchOutcome outcome) {
    try {
      String jsonResults =
          outcome.isServiceDown() ? "[]" : objectMapper.writeValueAsString(outcome.companies());

      eventPublisher.publishEvent(
          new VerificationCompletedEvent(
              vId,
              q,
              Instant.now(),
              jsonResults,
              outcome.isServiceDown() ? null : outcome.source(),
              res.status()));
    } catch (JsonProcessingException e) {
      log.error("Failed to serialize response", e);
    }
  }

  @SuppressWarnings("unused")
  CompanySearchResponse fallbackGetIdempotency(UUID id, Throwable t) {
    log.warn("Redis idempotency cache unavailable for {}", id);
    return null;
  }

  @SuppressWarnings("unused")
  void fallbackSaveQueryCache(
      String query, List<CompanyDto> data, VerificationSource source, Throwable t) {
    log.warn("Redis query cache unavailable for query [{}]. Reason: {}", query, t.getMessage());
  }

  @SuppressWarnings("unused")
  void fallbackSaveIdempotency(UUID verificationId, CompanySearchResponse response, Throwable ex) {
    log.warn("Redis is DOWN. Failed to save idempotency cache. Error: {}", ex.getMessage());
  }

  @SuppressWarnings("unused")
  void fallbackSilent(UUID id, CompanySearchResponse res, Throwable ex) {
    log.debug("Failed to save idempotency cache for {}: {}", id, ex.getMessage());
  }

  @SuppressWarnings("unused")
  void fallbackSilent(
      String query, List<CompanyDto> data, VerificationSource source, Throwable ex) {
    log.debug("Failed to save query cache for '{}': {}", query, ex.getMessage());
  }

  @SuppressWarnings("unused")
  CachedQueryResult fallbackGetQueryCache(String query, Throwable t) {
    log.warn("Redis query cache unavailable for GET: {}", query);
    return null;
  }

  private record CachedQueryResult(List<CompanyDto> companies, VerificationSource source) {}
}
