package com.incode.companysearchservice.verification.domain.model;

import com.incode.companysearchservice.common.exception.InconsistentVerificationStateException;
import com.incode.companysearchservice.verification.domain.enums.VerificationSource;
import com.incode.companysearchservice.verification.domain.enums.VerificationStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import java.time.OffsetDateTime;
import java.util.UUID;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Getter
@Setter
@Entity
@NoArgsConstructor
public class Verification {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "verification_id", nullable = false, unique = true)
  private UUID verificationId;

  @Column(name = "query_text", nullable = false)
  private String queryText;

  @Column(nullable = false)
  private OffsetDateTime timestamp;

  @Enumerated(EnumType.STRING)
  @JdbcTypeCode(SqlTypes.NAMED_ENUM)
  @Column(name = "status", nullable = false)
  private VerificationStatus status;

  @Enumerated(EnumType.STRING)
  @JdbcTypeCode(SqlTypes.NAMED_ENUM)
  @Column(name = "source")
  private VerificationSource source;

  @JdbcTypeCode(SqlTypes.JSON)
  private String result;

  @PrePersist
  protected void onCreate() {
    if (this.timestamp == null) {
      this.timestamp = OffsetDateTime.now();
    }
    validate();
  }

  private void validate() {
    if (status == VerificationStatus.SERVICE_UNAVAILABLE && source != null) {
      throw new InconsistentVerificationStateException(
          "Source must be null when status is SERVICE_UNAVAILABLE");
    }
    if (status != VerificationStatus.SERVICE_UNAVAILABLE && source == null) {
      throw new InconsistentVerificationStateException(
          "Source must be set when status is SUCCESS or NO_RESULTS");
    }
  }
}
