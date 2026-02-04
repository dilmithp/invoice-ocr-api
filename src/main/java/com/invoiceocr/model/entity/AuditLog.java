package com.invoiceocr.model.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Entity representing an audit log entry for API requests.
 * 
 * <p>
 * Follows Single Responsibility Principle - manages audit data only.
 * </p>
 */
@Entity
@Table(name = "audit_logs", indexes = {
    @Index(name = "idx_audit_logs_client_id", columnList = "clientId"),
    @Index(name = "idx_audit_logs_created_at", columnList = "createdAt"),
    @Index(name = "idx_audit_logs_endpoint", columnList = "endpoint")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AuditLog {

  @Id
  @GeneratedValue(strategy = GenerationType.UUID)
  private UUID id;

  @Column(name = "client_id")
  private String clientId;

  @Column(name = "endpoint")
  private String endpoint;

  @Column(name = "method", length = 10)
  private String method;

  @Column(name = "status_code")
  private Integer statusCode;

  @Column(name = "request_body", columnDefinition = "TEXT")
  private String requestBody;

  @Column(name = "response_body", columnDefinition = "TEXT")
  private String responseBody;

  @Column(name = "processing_time_ms")
  private Long processingTimeMs;

  @Column(name = "ip_address", length = 45)
  private String ipAddress;

  @Column(name = "user_agent", length = 500)
  private String userAgent;

  @Column(name = "error_message", length = 2000)
  private String errorMessage;

  @CreationTimestamp
  @Column(name = "created_at", nullable = false, updatable = false)
  private LocalDateTime createdAt;

  /**
   * Creates an audit log entry for a successful request.
   */
  public static AuditLog success(String clientId, String endpoint, String method,
      int statusCode, long processingTimeMs, String ipAddress) {
    return AuditLog.builder()
        .clientId(clientId)
        .endpoint(endpoint)
        .method(method)
        .statusCode(statusCode)
        .processingTimeMs(processingTimeMs)
        .ipAddress(ipAddress)
        .build();
  }

  /**
   * Creates an audit log entry for a failed request.
   */
  public static AuditLog failure(String clientId, String endpoint, String method,
      int statusCode, String errorMessage, String ipAddress) {
    return AuditLog.builder()
        .clientId(clientId)
        .endpoint(endpoint)
        .method(method)
        .statusCode(statusCode)
        .errorMessage(errorMessage)
        .ipAddress(ipAddress)
        .build();
  }
}
