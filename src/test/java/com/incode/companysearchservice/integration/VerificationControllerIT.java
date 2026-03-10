package com.incode.companysearchservice.integration;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.incode.companysearchservice.verification.application.CompanySearchProvider;
import com.incode.companysearchservice.verification.application.response.CompanyDto;
import com.incode.companysearchservice.verification.application.response.SearchOutcome;
import com.incode.companysearchservice.verification.domain.VerificationRepository;
import com.incode.companysearchservice.verification.domain.enums.VerificationSource;
import com.incode.companysearchservice.verification.domain.enums.VerificationStatus;
import com.incode.companysearchservice.verification.domain.model.Verification;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Transactional;

@Transactional
public class VerificationControllerIT extends BaseIntegrationTest {

  @Autowired private VerificationRepository verificationRepository;

  @MockitoBean private CompanySearchProvider searchProvider;

  @Test
  @DisplayName("Should perform search and eventually store result in DB (Async)")
  void shouldPerformNewSearchAndAuditIt() throws Exception {
    UUID vId = UUID.randomUUID();
    String query = "Incode";
    CompanyDto company = new CompanyDto("123", "Incode IT", "Ruma", "2024");

    when(searchProvider.executeSearchFlow(eq(vId), eq(query)))
        .thenReturn(
            SearchOutcome.of(
                List.of(company), VerificationSource.FREE, VerificationStatus.SUCCESS));

    mockMvc
        .perform(
            get("/verifications/backend-service")
                .param("verificationId", vId.toString())
                .param("query", query))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.result.name").value("Incode IT"));

    mockMvc
        .perform(get("/verifications/" + vId))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.status").value("SUCCESS"))
        .andExpect(jsonPath("$.queryText").value(query));
  }

  @Test
  @DisplayName("Should NOT call provider when result is already in database (Idempotency)")
  void shouldHitDbOnSecondCall() throws Exception {
    UUID vId = UUID.randomUUID();
    Verification v = new Verification();
    v.setVerificationId(vId);
    v.setQueryText("CachedQuery");
    v.setStatus(VerificationStatus.SUCCESS);
    v.setSource(VerificationSource.FREE);
    v.setResult("[{\"cin\":\"123\", \"name\":\"Stored Co\"}]");
    v.setTimestamp(OffsetDateTime.now());
    verificationRepository.saveAndFlush(v);

    mockMvc
        .perform(
            get("/verifications/backend-service")
                .param("verificationId", vId.toString())
                .param("query", "CachedQuery"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.verificationId").value(vId.toString()));

    verify(searchProvider, never()).executeSearchFlow(any(), any());
  }

  @Test
  @DisplayName("Should hit Redis Query Cache for same query with different verificationId")
  void shouldHitRedisQueryCacheForSameQuery() throws Exception {
    String query = "Incode";
    UUID firstVId = UUID.randomUUID();
    UUID secondVId = UUID.randomUUID();

    CompanyDto company = new CompanyDto("123", "Incode IT", "Ruma", "2024");
    when(searchProvider.executeSearchFlow(any(), eq(query)))
        .thenReturn(
            SearchOutcome.of(
                List.of(company), VerificationSource.FREE, VerificationStatus.SUCCESS));

    mockMvc
        .perform(
            get("/verifications/backend-service")
                .param("verificationId", firstVId.toString())
                .param("query", query))
        .andExpect(status().isOk());

    mockMvc
        .perform(
            get("/verifications/backend-service")
                .param("verificationId", secondVId.toString())
                .param("query", query))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.result.name").value("Incode IT"));

    verify(searchProvider, times(1)).executeSearchFlow(any(), any());
  }

  @Test
  @DisplayName("Should return SERVICE_UNAVAILABLE when Provider fails (Circuit Breaker/Fallback)")
  void shouldHandleProviderFailureGracefully() throws Exception {
    UUID vId = UUID.randomUUID();
    String query = "GlitchyCo";

    when(searchProvider.executeSearchFlow(any(), any())).thenReturn(SearchOutcome.serviceDown());

    mockMvc
        .perform(
            get("/verifications/backend-service")
                .param("verificationId", vId.toString())
                .param("query", query))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.status").value("SERVICE_UNAVAILABLE"));
  }

  @Test
  @DisplayName("Should return 404 for non-existent verification audit")
  void shouldReturn404WhenAuditNotFound() throws Exception {
    mockMvc.perform(get("/verifications/" + UUID.randomUUID())).andExpect(status().isNotFound());
  }
}
