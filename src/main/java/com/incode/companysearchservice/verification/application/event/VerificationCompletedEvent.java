package com.incode.companysearchservice.verification.application.event;

import com.incode.companysearchservice.verification.domain.enums.VerificationSource;
import com.incode.companysearchservice.verification.domain.enums.VerificationStatus;
import java.time.Instant;
import java.util.UUID;

public record VerificationCompletedEvent(
    UUID verificationId,
    String queryText,
    Instant timestamp,
    String resultJson,
    VerificationSource source,
    VerificationStatus status) {}
