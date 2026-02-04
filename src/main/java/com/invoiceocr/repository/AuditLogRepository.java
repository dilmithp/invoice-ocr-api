package com.invoiceocr.repository;

import com.invoiceocr.model.entity.AuditLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/**
 * Repository for AuditLog entity operations.
 * 
 * <p>
 * Follows Single Responsibility Principle - only handles AuditLog persistence.
 * </p>
 */
@Repository
public interface AuditLogRepository extends JpaRepository<AuditLog, UUID> {

  Page<AuditLog> findByClientId(String clientId, Pageable pageable);

  List<AuditLog> findByEndpoint(String endpoint);

  @Query("SELECT a FROM AuditLog a WHERE a.createdAt BETWEEN :startDate AND :endDate ORDER BY a.createdAt DESC")
  List<AuditLog> findByDateRange(
      @Param("startDate") LocalDateTime startDate,
      @Param("endDate") LocalDateTime endDate);

  @Query("SELECT a FROM AuditLog a WHERE a.statusCode >= 400 ORDER BY a.createdAt DESC")
  Page<AuditLog> findErrors(Pageable pageable);

  @Query("SELECT COUNT(a) FROM AuditLog a WHERE a.clientId = :clientId AND a.createdAt > :since")
  long countRequestsSince(@Param("clientId") String clientId, @Param("since") LocalDateTime since);

  @Query("SELECT AVG(a.processingTimeMs) FROM AuditLog a WHERE a.endpoint = :endpoint")
  Double averageProcessingTimeByEndpoint(@Param("endpoint") String endpoint);
}
