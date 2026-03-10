package com.incode.companysearchservice.verification.adapter.in;

import com.incode.companysearchservice.common.openapi.BadRequestApiResponse;
import com.incode.companysearchservice.common.openapi.InternalServerApiResponse;
import com.incode.companysearchservice.common.openapi.NotFoundApiResponse;
import com.incode.companysearchservice.verification.application.VerificationService;
import com.incode.companysearchservice.verification.application.response.CompanySearchResponse;
import com.incode.companysearchservice.verification.application.response.StoredVerificationResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@RestController
@RequestMapping("/verifications")
@RequiredArgsConstructor
@Tag(name = "Verification API", description = "Endpoints for company verification and history")
public class VerificationController {

  private final VerificationService verificationService;

  @Operation(
      summary = "Process company verification",
      description =
          "Triggers the search flow (FREE -> PREMIUM fallback). Returns 200 even if services are down, as per business requirements.")
  @ApiResponse(
      responseCode = "200",
      description = "Successful operation (Success, No Results, or Service Down states)")
  @BadRequestApiResponse
  @InternalServerApiResponse
  @GetMapping("/backend-service")
  public CompanySearchResponse search(
      @Parameter(
              description = "Caller provided GUID for tracking",
              example = "720e8400-e29b-41d4-a716-446655440000")
          @RequestParam
          UUID verificationId,
      @Parameter(description = "Company search query text", example = "IY1F6P49") @RequestParam
          String query) {
    log.info("Received request for company verify with verificationId {}", verificationId);
    return verificationService.processVerification(verificationId, query);
  }

  @Operation(summary = "Get stored verification by ID")
  @ApiResponse(responseCode = "200", description = "Verification found")
  @NotFoundApiResponse
  @InternalServerApiResponse
  @GetMapping("/{verificationId}")
  public StoredVerificationResponse getStoredVerification(@PathVariable UUID verificationId) {
    log.info("Received request for getting verification with verificationId {}", verificationId);
    return verificationService.getVerificationById(verificationId);
  }
}
