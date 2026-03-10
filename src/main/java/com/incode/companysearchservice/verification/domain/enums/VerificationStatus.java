package com.incode.companysearchservice.verification.domain.enums;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Current status of the verification process")
public enum VerificationStatus {
  @Schema(description = "At least one active company was found")
  SUCCESS,

  @Schema(description = "No active companies matched the search criteria")
  NO_RESULTS,

  @Schema(description = "Third party services failed to respond in time")
  SERVICE_UNAVAILABLE
}
