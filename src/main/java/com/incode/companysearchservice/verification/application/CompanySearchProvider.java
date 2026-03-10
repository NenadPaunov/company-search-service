package com.incode.companysearchservice.verification.application;

import com.incode.companysearchservice.common.exception.ThirdPartyUnavailableException;
import com.incode.companysearchservice.verification.adapter.out.client.FreeThirdPartyClient;
import com.incode.companysearchservice.verification.adapter.out.client.PremiumThirdPartyClient;
import com.incode.companysearchservice.verification.application.mapper.CompanyVerificationMapper;
import com.incode.companysearchservice.verification.application.response.CompanyDto;
import com.incode.companysearchservice.verification.application.response.SearchOutcome;
import com.incode.companysearchservice.verification.domain.enums.VerificationSource;
import com.incode.companysearchservice.verification.domain.enums.VerificationStatus;
import feign.FeignException;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class CompanySearchProvider {

  private final FreeThirdPartyClient freeClient;
  private final PremiumThirdPartyClient premiumClient;
  private final CompanyVerificationMapper mapper;

  @CircuitBreaker(name = "freeService", fallbackMethod = "fallbackFreeToPremium")
  public SearchOutcome executeSearchFlow(UUID verificationId, String query) {
    List<CompanyDto> results = mapper.fromFreeResponse(freeClient.search(query));

    if (!results.isEmpty()) {
      log.info("FREE returned {} results", results.size());
      return SearchOutcome.of(results, VerificationSource.FREE, VerificationStatus.SUCCESS);
    }

    log.debug("FREE returned empty, trying PREMIUM");
    return executePremiumSearch(verificationId, query);
  }

  SearchOutcome fallbackFreeToPremium(UUID verificationId, String query, Throwable ex) {

    if (ex instanceof NullPointerException
        || ex instanceof IllegalArgumentException
        || ex instanceof IllegalStateException) {

      log.error("Programming error in FREE service flow", ex);
      throw new RuntimeException("Internal error in verification flow", ex);
    }

    if (ex instanceof FeignException.ServiceUnavailable
        || ex instanceof ThirdPartyUnavailableException) {

      log.warn(
          "FREE service/simulator unavailable, falling back to PREMIUM. Reason: {}",
          ex.getMessage());
    } else {
      log.error("Unexpected error in FREE service flow, falling back to PREMIUM", ex);
    }

    return executePremiumSearch(verificationId, query);
  }

  SearchOutcome executePremiumSearch(UUID verificationId, String query) {
    try {
      List<CompanyDto> results = callPremiumService(verificationId, query);
      if (!results.isEmpty()) {
        log.info("PREMIUM returned {} results", results.size());
      }
      return SearchOutcome.of(results, VerificationSource.PREMIUM, VerificationStatus.SUCCESS);
    } catch (Exception e) {
      log.error("PREMIUM failed after retries", e);
      return SearchOutcome.serviceDown();
    }
  }

  @Retry(name = "premiumService")
  List<CompanyDto> callPremiumService(UUID verificationId, String query) {
    log.debug("Calling PREMIUM service");
    return mapper.fromPremiumResponse(premiumClient.search(query));
  }
}
