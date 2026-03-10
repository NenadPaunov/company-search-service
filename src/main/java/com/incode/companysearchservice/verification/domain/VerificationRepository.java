package com.incode.companysearchservice.verification.domain;

import com.incode.companysearchservice.verification.domain.model.Verification;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface VerificationRepository extends JpaRepository<Verification, Long> {

  Optional<Verification> findByVerificationId(UUID verificationId);
}
