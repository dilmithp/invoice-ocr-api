package com.invoiceocr.repository;

import com.invoiceocr.model.entity.BatchJob;
import com.invoiceocr.model.enums.ProcessingStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Repository for BatchJob entity operations.
 * 
 * <p>
 * Follows Single Responsibility Principle - only handles BatchJob persistence.
 * </p>
 */
@Repository
public interface BatchJobRepository extends JpaRepository<BatchJob, UUID> {

  Optional<BatchJob> findByBatchId(String batchId);

  List<BatchJob> findByClientId(String clientId);

  List<BatchJob> findByStatus(ProcessingStatus status);

  @Modifying
  @Transactional
  @Query("UPDATE BatchJob b SET b.completedFiles = b.completedFiles + 1 WHERE b.id = :id")
  void incrementCompletedFiles(@Param("id") UUID id);

  @Modifying
  @Transactional
  @Query("UPDATE BatchJob b SET b.failedFiles = b.failedFiles + 1 WHERE b.id = :id")
  void incrementFailedFiles(@Param("id") UUID id);

  @Modifying
  @Transactional
  @Query("UPDATE BatchJob b SET b.status = :status WHERE b.id = :id")
  void updateStatus(@Param("id") UUID id, @Param("status") ProcessingStatus status);

  @Query("SELECT b FROM BatchJob b WHERE b.status IN :statuses ORDER BY b.createdAt ASC")
  List<BatchJob> findByStatusIn(@Param("statuses") List<ProcessingStatus> statuses);

  boolean existsByBatchId(String batchId);
}
