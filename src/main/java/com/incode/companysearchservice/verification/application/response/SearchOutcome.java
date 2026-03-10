package com.incode.companysearchservice.verification.application.response;

import com.incode.companysearchservice.verification.domain.enums.VerificationSource;
import com.incode.companysearchservice.verification.domain.enums.VerificationStatus;
import java.util.List;

public record SearchOutcome(
    List<CompanyDto> companies, VerificationSource source, VerificationStatus status) {

  public boolean isServiceDown() {
    return status == VerificationStatus.SERVICE_UNAVAILABLE;
  }

  public static SearchOutcome of(
      List<CompanyDto> companies, VerificationSource source, VerificationStatus status) {
    return new SearchOutcome(companies, source, status);
  }

  public static SearchOutcome serviceDown() {
    return new SearchOutcome(List.of(), null, VerificationStatus.SERVICE_UNAVAILABLE);
  }

  public boolean hasCompanies() {
    return this.companies != null && !this.companies.isEmpty();
  }
}
