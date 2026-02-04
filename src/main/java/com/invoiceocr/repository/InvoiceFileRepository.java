package com.invoiceocr.repository;

import com.invoiceocr.model.entity.InvoiceFile;
import com.invoiceocr.model.enums.ProcessingStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Repository for InvoiceFile entity operations.
 * 
 * <p>
 * Follows Single Responsibility Principle - only handles InvoiceFile
 * persistence.
 * </p>
 */
@Repository
public interface InvoiceFileRepository extends JpaRepository<InvoiceFile, UUID> {

  Optional<InvoiceFile> findByFileId(String fileId);

  Optional<InvoiceFile> findByFileHash(String fileHash);

  List<InvoiceFile> findByBatchJobId(UUID batchJobId);

  Page<InvoiceFile> findByBatchJobId(UUID batchJobId, Pageable pageable);

  @Query("SELECT f FROM InvoiceFile f WHERE f.batchJob.id = :batchJobId AND f.status = :status")
  Page<InvoiceFile> findByBatchJobIdAndStatus(
      @Param("batchJobId") UUID batchJobId,
      @Param("status") ProcessingStatus status,
      Pageable pageable);

  @Query("SELECT f FROM InvoiceFile f WHERE f.status = :status ORDER BY f.createdAt ASC")
  List<InvoiceFile> findByStatusOrderByCreatedAt(@Param("status") ProcessingStatus status);

  @Query("SELECT COUNT(f) FROM InvoiceFile f WHERE f.batchJob.id = :batchJobId AND f.status = :status")
  long countByBatchJobIdAndStatus(@Param("batchJobId") UUID batchJobId, @Param("status") ProcessingStatus status);

  boolean existsByFileHash(String fileHash);

  @Query("SELECT f FROM InvoiceFile f WHERE f.batchJob.batchId = :batchId AND f.fileId = :fileId")
  Optional<InvoiceFile> findByBatchIdAndFileId(@Param("batchId") String batchId, @Param("fileId") String fileId);
}
