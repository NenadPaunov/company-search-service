package com.incode.companysearchservice.verification.domain.enums;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Current source of the verification process")
public enum VerificationSource {
  @Schema(description = "Company information was found on free third party service")
  FREE,
  @Schema(description = "Company information was found on premium third party service")
  PREMIUM
}
