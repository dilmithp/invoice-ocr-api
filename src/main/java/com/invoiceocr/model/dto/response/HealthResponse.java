package com.invoiceocr.model.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.*;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * Response DTO for health check endpoint.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class HealthResponse {

  private String status;

  private Map<String, String> services;

  private String version;

  private LocalDateTime timestamp;

  /**
   * Creates a healthy response.
   */
  public static HealthResponse healthy(Map<String, String> services, String version) {
    return HealthResponse.builder()
        .status("healthy")
        .services(services)
        .version(version)
        .timestamp(LocalDateTime.now())
        .build();
  }

  /**
   * Creates an unhealthy response.
   */
  public static HealthResponse unhealthy(Map<String, String> services, String version) {
    return HealthResponse.builder()
        .status("unhealthy")
        .services(services)
        .version(version)
        .timestamp(LocalDateTime.now())
        .build();
  }
}
