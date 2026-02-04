package com.invoiceocr.model.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Entity representing an API key for client authentication.
 * 
 * <p>
 * Follows Single Responsibility Principle - manages API key data only.
 * </p>
 */
@Entity
@Table(name = "api_keys", indexes = {
    @Index(name = "idx_api_keys_api_key", columnList = "apiKey"),
    @Index(name = "idx_api_keys_client_id", columnList = "clientId")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ApiKey {

  @Id
  @GeneratedValue(strategy = GenerationType.UUID)
  private UUID id;

  @Column(name = "client_id", unique = true, nullable = false)
  private String clientId;

  @Column(name = "api_key", unique = true, nullable = false)
  private String apiKey;

  @Column(name = "client_name", length = 500)
  private String clientName;

  @Column(name = "is_active")
  @Builder.Default
  private Boolean isActive = true;

  @Column(name = "rate_limit_per_minute")
  @Builder.Default
  private Integer rateLimitPerMinute = 100;

  @Column(name = "allowed_origins", length = 2000)
  private String allowedOrigins;

  @Column(name = "description", length = 1000)
  private String description;

  @CreationTimestamp
  @Column(name = "created_at", nullable = false, updatable = false)
  private LocalDateTime createdAt;

  @Column(name = "expires_at")
  private LocalDateTime expiresAt;

  @Column(name = "last_used_at")
  private LocalDateTime lastUsedAt;

  /**
   * Checks if the API key is valid (active and not expired).
   * 
   * @return true if valid
   */
  public boolean isValid() {
    if (!Boolean.TRUE.equals(isActive)) {
      return false;
    }
    if (expiresAt != null && expiresAt.isBefore(LocalDateTime.now())) {
      return false;
    }
    return true;
  }

  /**
   * Updates the last used timestamp.
   */
  public void updateLastUsed() {
    this.lastUsedAt = LocalDateTime.now();
  }
}
