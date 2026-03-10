package com.incode.companysearchservice.verification.application;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.incode.companysearchservice.common.exception.ThirdPartyUnavailableException;
import com.incode.companysearchservice.thirdparty.application.response.FreeCompanyResponse;
import com.incode.companysearchservice.thirdparty.application.response.PremiumCompanyResponse;
import com.incode.companysearchservice.verification.adapter.out.client.FreeThirdPartyClient;
import com.incode.companysearchservice.verification.adapter.out.client.PremiumThirdPartyClient;
import com.incode.companysearchservice.verification.application.mapper.CompanyVerificationMapper;
import com.incode.companysearchservice.verification.application.response.CompanyDto;
import com.incode.companysearchservice.verification.application.response.SearchOutcome;
import com.incode.companysearchservice.verification.domain.enums.VerificationSource;
import com.incode.companysearchservice.verification.domain.enums.VerificationStatus;
import feign.FeignException;
import java.time.LocalDate;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class CompanySearchProviderTest {

  @Mock private FreeThirdPartyClient freeClient;

  @Mock private PremiumThirdPartyClient premiumClient;

  @Mock private CompanyVerificationMapper mapper;

  @InjectMocks private CompanySearchProvider searchProvider;

  private final UUID vId = UUID.randomUUID();
  private final String query = "Incode";

  @Test
  void executeSearchFlow_FreeReturnsResults_ReturnsFreeOutcome() {
    FreeCompanyResponse mockFreeResponse =
        new FreeCompanyResponse("123", "Incode", LocalDate.now(), "Ruma", true);
    List<FreeCompanyResponse> mockList = List.of(mockFreeResponse);

    CompanyDto dto = new CompanyDto("123", "Incode", "Ruma", "2020");
    List<CompanyDto> mappedList = List.of(dto);

    when(freeClient.search(query)).thenReturn(mockList);
    when(mapper.fromFreeResponse(mockList)).thenReturn(mappedList);

    SearchOutcome outcome = searchProvider.executeSearchFlow(vId, query);

    assertEquals(VerificationSource.FREE, outcome.source());
    assertEquals(VerificationStatus.SUCCESS, outcome.status());
    assertEquals(1, outcome.companies().size());
    verifyNoInteractions(premiumClient);
  }

  @Test
  void executeSearchFlow_FreeReturnsEmpty_CallsPremium() {
    when(freeClient.search(query)).thenReturn(Collections.emptyList());
    when(mapper.fromFreeResponse(any())).thenReturn(Collections.emptyList());

    when(premiumClient.search(query)).thenReturn(List.of());
    when(mapper.fromPremiumResponse(any())).thenReturn(List.of());

    SearchOutcome outcome = searchProvider.executeSearchFlow(vId, query);

    assertEquals(VerificationSource.PREMIUM, outcome.source());
    verify(premiumClient, times(1)).search(query);
  }

  @Test
  void fallbackFreeToPremium_ProgrammingError_ThrowsRuntimeException() {
    Throwable npe = new NullPointerException("Bug in code");

    assertThrows(
        RuntimeException.class, () -> searchProvider.fallbackFreeToPremium(vId, query, npe));

    verifyNoInteractions(premiumClient);
  }

  @Test
  void fallbackFreeToPremium_FeignServiceUnavailable_CallsPremium() {
    FeignException.ServiceUnavailable ex = mock(FeignException.ServiceUnavailable.class);
    when(premiumClient.search(query)).thenReturn(List.of());
    when(mapper.fromPremiumResponse(any())).thenReturn(List.of());

    SearchOutcome outcome = searchProvider.fallbackFreeToPremium(vId, query, ex);

    assertEquals(VerificationSource.PREMIUM, outcome.source());
    verify(premiumClient).search(query);
  }

  @Test
  void fallbackFreeToPremium_ThirdPartyUnavailable_CallsPremium() {
    Throwable ex = new ThirdPartyUnavailableException("Simulator down");
    when(premiumClient.search(query)).thenReturn(List.of());
    when(mapper.fromPremiumResponse(any())).thenReturn(List.of());

    SearchOutcome outcome = searchProvider.fallbackFreeToPremium(vId, query, ex);

    assertEquals(VerificationSource.PREMIUM, outcome.source());
    verify(premiumClient).search(query);
  }

  @Test
  void fallbackFreeToPremium_UnexpectedException_CallsPremium() {
    Throwable ex = new RuntimeException("Something weird happened");
    when(premiumClient.search(query)).thenReturn(List.of());
    when(mapper.fromPremiumResponse(any())).thenReturn(List.of());

    SearchOutcome outcome = searchProvider.fallbackFreeToPremium(vId, query, ex);

    assertEquals(VerificationSource.PREMIUM, outcome.source());
    verify(premiumClient).search(query);
  }

  @Test
  void executePremiumSearch_PremiumReturnsResults_ReturnsPremiumOutcome() {
    PremiumCompanyResponse mockPremiumResponse =
        new PremiumCompanyResponse("456", "Premium Incode", LocalDate.now(), "Ruma", true);
    List<PremiumCompanyResponse> mockList = List.of(mockPremiumResponse);

    CompanyDto dto = new CompanyDto("456", "Premium Incode", "Ruma", "2021");
    List<CompanyDto> mappedList = List.of(dto);

    when(premiumClient.search(query)).thenReturn(mockList);
    when(mapper.fromPremiumResponse(mockList)).thenReturn(mappedList);

    SearchOutcome outcome = searchProvider.executePremiumSearch(vId, query);

    assertEquals(VerificationSource.PREMIUM, outcome.source());
    assertEquals(VerificationStatus.SUCCESS, outcome.status());
    assertEquals("456", outcome.companies().get(0).cin());
  }

  @Test
  void executePremiumSearch_PremiumFails_ReturnsServiceDown() {
    when(premiumClient.search(query)).thenThrow(new RuntimeException("API Down"));

    SearchOutcome outcome = searchProvider.executePremiumSearch(vId, query);

    assertTrue(outcome.isServiceDown());
    assertEquals(VerificationStatus.SERVICE_UNAVAILABLE, outcome.status());
  }

  @Test
  void callPremiumService_Success_ReturnsMappedResults() {
    when(premiumClient.search(query)).thenReturn(List.of());
    when(mapper.fromPremiumResponse(any())).thenReturn(List.of(new CompanyDto("1", "A", "B", "C")));

    List<CompanyDto> results = searchProvider.callPremiumService(vId, query);

    assertEquals(1, results.size());
    verify(premiumClient).search(query);
  }
}
