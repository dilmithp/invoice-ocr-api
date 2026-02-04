package com.invoiceocr.controller;

import com.invoiceocr.model.dto.response.HealthResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.sql.DataSource;
import java.sql.Connection;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * REST controller for health check endpoints.
 * 
 * <p>
 * Follows Single Responsibility Principle - handles health check HTTP endpoints
 * only.
 * </p>
 */
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Health", description = "Health check endpoints")
public class HealthController {

  private final DataSource dataSource;
  private final StringRedisTemplate redisTemplate;

  @Value("${spring.application.name:invoice-ocr-api}")
  private String applicationName;

  @Value("${info.app.version:1.0.0}")
  private String appVersion;

  @GetMapping("/health")
  @Operation(summary = "Health check", description = "Returns the health status of the API and its dependencies")
  @ApiResponses(value = {
      @ApiResponse(responseCode = "200", description = "Service is healthy", content = @Content(schema = @Schema(implementation = HealthResponse.class))),
      @ApiResponse(responseCode = "503", description = "Service is unhealthy")
  })
  public ResponseEntity<HealthResponse> healthCheck() {
    Map<String, String> services = new LinkedHashMap<>();
    boolean allHealthy = true;

    // Check database
    try {
      checkDatabase();
      services.put("database", "up");
    } catch (Exception e) {
      log.error("Database health check failed: {}", e.getMessage());
      services.put("database", "down");
      allHealthy = false;
    }

    // Check Redis
    try {
      checkRedis();
      services.put("redis", "up");
    } catch (Exception e) {
      log.error("Redis health check failed: {}", e.getMessage());
      services.put("redis", "down");
      allHealthy = false;
    }

    // Note: External services (Document AI, OpenAI, GCS) are not checked
    // to avoid unnecessary API calls on health checks
    services.put("google_document_ai", "configured");
    services.put("openai_api", "configured");
    services.put("storage", "configured");

    HealthResponse response = allHealthy
        ? HealthResponse.healthy(services, appVersion)
        : HealthResponse.unhealthy(services, appVersion);

    if (allHealthy) {
      return ResponseEntity.ok(response);
    } else {
      return ResponseEntity.status(503).body(response);
    }
  }

  /**
   * Checks database connectivity.
   */
  private void checkDatabase() throws Exception {
    try (Connection connection = dataSource.getConnection()) {
      if (!connection.isValid(5)) {
        throw new RuntimeException("Database connection is not valid");
      }
    }
  }

  /**
   * Checks Redis connectivity.
   */
  private void checkRedis() {
    String result = redisTemplate.getConnectionFactory()
        .getConnection()
        .ping();
    if (!"PONG".equalsIgnoreCase(result)) {
      throw new RuntimeException("Redis ping failed");
    }
  }
}
