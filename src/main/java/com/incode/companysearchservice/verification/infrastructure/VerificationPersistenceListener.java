package com.incode.companysearchservice.verification.infrastructure;

import com.incode.companysearchservice.verification.application.event.VerificationCompletedEvent;
import com.incode.companysearchservice.verification.application.mapper.VerificationMapper;
import com.incode.companysearchservice.verification.domain.VerificationRepository;
import com.incode.companysearchservice.verification.domain.model.Verification;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class VerificationPersistenceListener {

  private final VerificationRepository repository;
  private final VerificationMapper verificationMapper;

  @Async("asyncExecutor")
  @EventListener
  public void handleVerificationCompleted(VerificationCompletedEvent event) {
    try {
      Verification record = verificationMapper.toEntity(event);

      repository.save(record);
      log.info("Verification {} saved to database.", event.verificationId());

    } catch (DataIntegrityViolationException e) {
      log.warn("Verification {} already exists in DB. Skipping duplicate.", event.verificationId());
    } catch (Exception e) {
      log.error("Serious error while persisting verification {}", event.verificationId(), e);
    }
  }
}
