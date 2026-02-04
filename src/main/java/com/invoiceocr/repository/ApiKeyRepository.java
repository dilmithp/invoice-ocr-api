package com.invoiceocr.repository;

import com.invoiceocr.model.entity.ApiKey;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

/**
 * Repository for ApiKey entity operations.
 * 
 * <p>
 * Follows Single Responsibility Principle - only handles ApiKey persistence.
 * </p>
 */
@Repository
public interface ApiKeyRepository extends JpaRepository<ApiKey, UUID> {

  Optional<ApiKey> findByApiKey(String apiKey);

  Optional<ApiKey> findByClientId(String clientId);

  @Query("SELECT a FROM ApiKey a WHERE a.apiKey = :apiKey AND a.isActive = true")
  Optional<ApiKey> findActiveByApiKey(@Param("apiKey") String apiKey);

  @Query("SELECT a FROM ApiKey a WHERE a.apiKey = :apiKey AND a.isActive = true AND (a.expiresAt IS NULL OR a.expiresAt > :now)")
  Optional<ApiKey> findValidApiKey(@Param("apiKey") String apiKey, @Param("now") LocalDateTime now);

  @Modifying
  @Transactional
  @Query("UPDATE ApiKey a SET a.lastUsedAt = :lastUsed WHERE a.id = :id")
  void updateLastUsed(@Param("id") UUID id, @Param("lastUsed") LocalDateTime lastUsed);

  boolean existsByClientId(String clientId);

  boolean existsByApiKey(String apiKey);
}
