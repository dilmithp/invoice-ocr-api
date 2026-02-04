package com.invoiceocr.model.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.*;

import java.time.LocalDateTime;

/**
 * Standard error response DTO.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ErrorResponse {

  private String error;

  private String message;

  private String details;

  private String path;

  private Integer statusCode;

  private String timestamp;

  /**
   * Creates an error response.
   */
  public static ErrorResponse of(String error, String message) {
    return ErrorResponse.builder()
        .error(error)
        .message(message)
        .timestamp(LocalDateTime.now().toString())
        .build();
  }

  /**
   * Creates an error response with path.
   */
  public static ErrorResponse of(String error, String message, String path) {
    return ErrorResponse.builder()
        .error(error)
        .message(message)
        .path(path)
        .timestamp(LocalDateTime.now().toString())
        .build();
  }

  /**
   * Creates an error response with details.
   */
  public static ErrorResponse withDetails(String error, String message, String details) {
    return ErrorResponse.builder()
        .error(error)
        .message(message)
        .details(details)
        .timestamp(LocalDateTime.now().toString())
        .build();
  }
}
