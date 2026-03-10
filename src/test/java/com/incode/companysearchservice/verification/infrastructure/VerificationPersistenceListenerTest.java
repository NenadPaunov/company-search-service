package com.incode.companysearchservice.verification.infrastructure;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.incode.companysearchservice.verification.application.event.VerificationCompletedEvent;
import com.incode.companysearchservice.verification.application.mapper.VerificationMapper;
import com.incode.companysearchservice.verification.domain.VerificationRepository;
import com.incode.companysearchservice.verification.domain.enums.VerificationSource;
import com.incode.companysearchservice.verification.domain.enums.VerificationStatus;
import com.incode.companysearchservice.verification.domain.model.Verification;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;

@ExtendWith(MockitoExtension.class)
class VerificationPersistenceListenerTest {

  @Mock private VerificationRepository repository;

  @Mock private VerificationMapper verificationMapper;

  @InjectMocks private VerificationPersistenceListener listener;

  private final VerificationCompletedEvent event =
      new VerificationCompletedEvent(
          UUID.randomUUID(),
          "query",
          Instant.now(),
          "[]",
          VerificationSource.FREE,
          VerificationStatus.SUCCESS);

  @Test
  void handleVerificationCompleted_Success_SavesToDatabase() {
    Verification verification = new Verification();
    when(verificationMapper.toEntity(event)).thenReturn(verification);

    listener.handleVerificationCompleted(event);

    verify(repository, times(1)).save(verification);
  }

  @Test
  void handleVerificationCompleted_Duplicate_LogsWarningAndContinues() {
    Verification verification = new Verification();
    when(verificationMapper.toEntity(event)).thenReturn(verification);
    when(repository.save(any())).thenThrow(new DataIntegrityViolationException("Duplicate"));

    listener.handleVerificationCompleted(event);

    verify(repository).save(verification);
  }

  @Test
  void handleVerificationCompleted_GeneralException_LogsError() {
    when(verificationMapper.toEntity(event)).thenThrow(new RuntimeException("Mapping failed"));

    listener.handleVerificationCompleted(event);

    verifyNoInteractions(repository);
  }
}
