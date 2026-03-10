package com.incode.companysearchservice.verification.application.response;

import com.incode.companysearchservice.verification.domain.enums.VerificationSource;
import com.incode.companysearchservice.verification.domain.enums.VerificationStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Schema(description = "Detailed verification record stored in the system audit log")
public record StoredVerificationResponse(
    @Schema(
            description = "Unique GUID of the verification",
            example = "010e8400-e29b-41d4-a716-446655441000")
        UUID verificationId,
    @Schema(description = "The original search query string", example = "IY1F6P49")
        String queryText,
    @Schema(description = "Timestamp when the verification was performed") Instant timestamp,
    @Schema(description = "Final status of the verification process") VerificationStatus status,
    @Schema(description = "The third-party provider that fulfilled the request")
        VerificationSource source,
    @Schema(description = "The primary matching active company (if found)") CompanyDto result,
    @Schema(description = "List of other active companies matching the query")
        List<CompanyDto> otherResults) {}
