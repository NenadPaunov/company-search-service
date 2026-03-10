package com.incode.companysearchservice.common.exception.handler;

import com.incode.companysearchservice.common.exception.InconsistentVerificationStateException;
import com.incode.companysearchservice.common.exception.VerificationNotFoundException;
import com.incode.companysearchservice.common.response.ErrorResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

  @ExceptionHandler(VerificationNotFoundException.class)
  public ResponseEntity<ErrorResponse> handleVerificationNotFound(
      VerificationNotFoundException ex) {
    log.warn("Verification not found: {}", ex.getMessage());
    return buildResponse(HttpStatus.NOT_FOUND, "VERIFICATION_NOT_FOUND", ex.getMessage());
  }

  @ExceptionHandler(InconsistentVerificationStateException.class)
  public ResponseEntity<ErrorResponse> handleInconsistentState(
      InconsistentVerificationStateException ex) {
    log.error("Data inconsistency detected for verification: {}", ex.getMessage());
    return buildResponse(HttpStatus.CONFLICT, "INCONSISTENT_STATE", ex.getMessage());
  }

  @ExceptionHandler(MethodArgumentTypeMismatchException.class)
  public ResponseEntity<ErrorResponse> handleTypeMismatchException(
      MethodArgumentTypeMismatchException ex) {
    String message =
        String.format("The parameter '%s' has an invalid value: '%s'", ex.getName(), ex.getValue());
    log.warn("Type mismatch error: {}", message);
    return buildResponse(HttpStatus.BAD_REQUEST, "INVALID_PARAMETER", message);
  }

  @ExceptionHandler(Exception.class)
  public ResponseEntity<ErrorResponse> handleAllUncaughtException(Exception ex) {
    log.error("Internal Server Error: ", ex);
    return buildResponse(
        HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_SERVER_ERROR", "An unexpected error occurred.");
  }

  private ResponseEntity<ErrorResponse> buildResponse(
      HttpStatus status, String errorCode, String message) {
    return ResponseEntity.status(status)
        .body(new ErrorResponse(errorCode, status.value(), message));
  }
}
