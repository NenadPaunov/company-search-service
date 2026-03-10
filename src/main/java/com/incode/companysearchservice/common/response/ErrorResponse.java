package com.incode.companysearchservice.common.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;
import java.util.List;

@Schema(description = "Standard error response object")
public record ErrorResponse(
    @Schema(description = "Internal error code", example = "VERIFICATION_NOT_FOUND")
        String errorCode,
    @Schema(
            description = "Human-readable error message",
            example = "Verification with ID 720e8400... not found")
        String message,
    @Schema(description = "HTTP status code", example = "404") Integer status,
    @Schema(description = "Timestamp when the error occurred", pattern = "yyyy-MM-dd'T'HH:mm:ss")
        LocalDateTime timestamp,
    @JsonInclude(JsonInclude.Include.NON_NULL)
        @Schema(description = "List of specific field validation errors (optional)")
        List<ValidationError> errors) {
  public ErrorResponse(String errorCode, Integer status, String message) {
    this(errorCode, message, status, LocalDateTime.now(), null);
  }

  public ErrorResponse(
      String errorCode, Integer status, String message, List<ValidationError> errors) {
    this(errorCode, message, status, LocalDateTime.now(), errors);
  }

  @Schema(description = "Details about a specific field validation failure")
  public record ValidationError(
      @Schema(description = "Name of the field that failed validation", example = "query")
          String field,
      @Schema(description = "Validation failure reason", example = "must not be blank")
          String message) {}
}
