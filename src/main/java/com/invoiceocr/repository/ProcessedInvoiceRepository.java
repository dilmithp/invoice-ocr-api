package com.invoiceocr.repository;

import com.invoiceocr.model.entity.ProcessedInvoice;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Repository for ProcessedInvoice entity operations.
 * 
 * <p>
 * Follows Single Responsibility Principle - only handles ProcessedInvoice
 * persistence.
 * </p>
 */
@Repository
public interface ProcessedInvoiceRepository extends JpaRepository<ProcessedInvoice, UUID> {

  Optional<ProcessedInvoice> findByInvoiceFileId(UUID invoiceFileId);

  List<ProcessedInvoice> findByRequiresReviewTrue();

  List<ProcessedInvoice> findByVendorName(String vendorName);

  List<ProcessedInvoice> findByInvoiceNumber(String invoiceNumber);

  @Query("SELECT p FROM ProcessedInvoice p WHERE p.invoiceDate BETWEEN :startDate AND :endDate")
  List<ProcessedInvoice> findByInvoiceDateBetween(
      @Param("startDate") LocalDate startDate,
      @Param("endDate") LocalDate endDate);

  @Query("SELECT p FROM ProcessedInvoice p WHERE p.overallConfidence < :threshold")
  List<ProcessedInvoice> findLowConfidenceInvoices(@Param("threshold") BigDecimal threshold);

  @Query("SELECT p FROM ProcessedInvoice p WHERE p.invoiceFile.fileHash = :fileHash")
  Optional<ProcessedInvoice> findByFileHash(@Param("fileHash") String fileHash);

  @Query("SELECT SUM(p.totalAmount) FROM ProcessedInvoice p WHERE p.vendorName = :vendorName")
  BigDecimal sumTotalByVendor(@Param("vendorName") String vendorName);
}
