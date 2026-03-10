package com.incode.companysearchservice.verification.application.response;

import com.incode.companysearchservice.verification.domain.enums.VerificationSource;
import com.incode.companysearchservice.verification.domain.enums.VerificationStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import java.util.UUID;

@Schema(description = "Main response object for company search")
public record CompanySearchResponse(
    @Schema(example = "720e8400-e29b-41d4-a716-446655440000") UUID verificationId,
    @Schema(example = "IY1F6P49") String query,
    @Schema(example = "SUCCESS") VerificationStatus status,
    @Schema(example = "FREE") VerificationSource source,
    @Schema(description = "Primary active company found") CompanyDto result,
    @Schema(description = "Additional active companies found") List<CompanyDto> otherResults) {
  public static CompanySearchResponse success(
      UUID verificationId,
      String query,
      CompanyDto result,
      VerificationSource source,
      List<CompanyDto> otherResults) {
    return new CompanySearchResponse(
        verificationId, query, VerificationStatus.SUCCESS, source, result, otherResults);
  }

  public static CompanySearchResponse noResults(UUID verificationId, String query) {
    return new CompanySearchResponse(
        verificationId, query, VerificationStatus.NO_RESULTS, null, null, List.of());
  }

  public static CompanySearchResponse serviceDown(UUID verificationId, String query) {
    return new CompanySearchResponse(
        verificationId, query, VerificationStatus.SERVICE_UNAVAILABLE, null, null, List.of());
  }
}
