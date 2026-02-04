package com.invoiceocr.exception;

import com.invoiceocr.model.dto.response.ErrorResponse;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

import java.time.ZonedDateTime;

/**
 * Global exception handler for the API.
 * 
 * <p>
 * Follows Single Responsibility Principle - centralized exception handling.
 * </p>
 */
@RestControllerAdvice
@Slf4j
public class GlobalExceptionHandler {

  @ExceptionHandler(ResourceNotFoundException.class)
  public ResponseEntity<ErrorResponse> handleResourceNotFound(
      ResourceNotFoundException ex, HttpServletRequest request) {
    log.warn("Resource not found: {}", ex.getMessage());

    ErrorResponse error = ErrorResponse.builder()
        .error("not_found")
        .message(ex.getMessage())
        .statusCode(HttpStatus.NOT_FOUND.value())
        .path(request.getRequestURI())
        .timestamp(ZonedDateTime.now().toString())
        .build();

    return ResponseEntity.status(HttpStatus.NOT_FOUND).body(error);
  }

  @ExceptionHandler(InvalidFileException.class)
  public ResponseEntity<ErrorResponse> handleInvalidFile(
      InvalidFileException ex, HttpServletRequest request) {
    log.warn("Invalid file: {}", ex.getMessage());

    ErrorResponse error = ErrorResponse.builder()
        .error("invalid_file")
        .message(ex.getMessage())
        .statusCode(HttpStatus.BAD_REQUEST.value())
        .path(request.getRequestURI())
        .timestamp(ZonedDateTime.now().toString())
        .build();

    return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(error);
  }

  @ExceptionHandler(ProcessingException.class)
  public ResponseEntity<ErrorResponse> handleProcessingException(
      ProcessingException ex, HttpServletRequest request) {
    log.error("Processing error: {}", ex.getMessage(), ex);

    ErrorResponse error = ErrorResponse.builder()
        .error("processing_error")
        .message(ex.getMessage())
        .statusCode(HttpStatus.INTERNAL_SERVER_ERROR.value())
        .path(request.getRequestURI())
        .timestamp(ZonedDateTime.now().toString())
        .build();

    return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(error);
  }

  @ExceptionHandler(RateLimitExceededException.class)
  public ResponseEntity<ErrorResponse> handleRateLimitExceeded(
      RateLimitExceededException ex, HttpServletRequest request) {
    log.warn("Rate limit exceeded: {}", ex.getMessage());

    ErrorResponse error = ErrorResponse.builder()
        .error("rate_limit_exceeded")
        .message(ex.getMessage())
        .statusCode(HttpStatus.TOO_MANY_REQUESTS.value())
        .path(request.getRequestURI())
        .timestamp(ZonedDateTime.now().toString())
        .build();

    return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS).body(error);
  }

  @ExceptionHandler(MaxUploadSizeExceededException.class)
  public ResponseEntity<ErrorResponse> handleMaxUploadSize(
      MaxUploadSizeExceededException ex, HttpServletRequest request) {
    log.warn("File too large: {}", ex.getMessage());

    ErrorResponse error = ErrorResponse.builder()
        .error("file_too_large")
        .message("File size exceeds the maximum allowed limit of 20MB")
        .statusCode(HttpStatus.PAYLOAD_TOO_LARGE.value())
        .path(request.getRequestURI())
        .timestamp(ZonedDateTime.now().toString())
        .build();

    return ResponseEntity.status(HttpStatus.PAYLOAD_TOO_LARGE).body(error);
  }

  @ExceptionHandler(MethodArgumentNotValidException.class)
  public ResponseEntity<ErrorResponse> handleValidationException(
      MethodArgumentNotValidException ex, HttpServletRequest request) {
    log.warn("Validation error: {}", ex.getMessage());

    String message = ex.getBindingResult().getFieldErrors().stream()
        .findFirst()
        .map(error -> error.getField() + ": " + error.getDefaultMessage())
        .orElse("Validation failed");

    ErrorResponse error = ErrorResponse.builder()
        .error("validation_error")
        .message(message)
        .statusCode(HttpStatus.BAD_REQUEST.value())
        .path(request.getRequestURI())
        .timestamp(ZonedDateTime.now().toString())
        .build();

    return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(error);
  }

  @ExceptionHandler(IllegalArgumentException.class)
  public ResponseEntity<ErrorResponse> handleIllegalArgument(
      IllegalArgumentException ex, HttpServletRequest request) {
    log.warn("Illegal argument: {}", ex.getMessage());

    ErrorResponse error = ErrorResponse.builder()
        .error("invalid_request")
        .message(ex.getMessage())
        .statusCode(HttpStatus.BAD_REQUEST.value())
        .path(request.getRequestURI())
        .timestamp(ZonedDateTime.now().toString())
        .build();

    return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(error);
  }

  @ExceptionHandler(Exception.class)
  public ResponseEntity<ErrorResponse> handleGenericException(
      Exception ex, HttpServletRequest request) {
    log.error("Unexpected error: {}", ex.getMessage(), ex);

    ErrorResponse error = ErrorResponse.builder()
        .error("internal_error")
        .message("An unexpected error occurred. Please try again later.")
        .statusCode(HttpStatus.INTERNAL_SERVER_ERROR.value())
        .path(request.getRequestURI())
        .timestamp(ZonedDateTime.now().toString())
        .build();

    return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(error);
  }
}
