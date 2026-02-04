package com.invoiceocr.model.entity;

import com.invoiceocr.model.enums.ProcessingStatus;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Entity representing an individual invoice file within a batch or standalone.
 * 
 * <p>
 * Follows Single Responsibility Principle - manages invoice file metadata only.
 * </p>
 */
@Entity
@Table(name = "invoice_files", indexes = {
    @Index(name = "idx_invoice_files_file_id", columnList = "fileId"),
    @Index(name = "idx_invoice_files_file_hash", columnList = "fileHash"),
    @Index(name = "idx_invoice_files_status", columnList = "status")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class InvoiceFile {

  @Id
  @GeneratedValue(strategy = GenerationType.UUID)
  private UUID id;

  @Column(name = "file_id", unique = true, nullable = false)
  private String fileId;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "batch_id")
  private BatchJob batchJob;

  @Column(name = "file_name", nullable = false, length = 500)
  private String fileName;

  @Column(name = "file_hash", nullable = false, length = 64)
  private String fileHash;

  @Column(name = "file_size_bytes")
  private Long fileSizeBytes;

  @Column(name = "mime_type", length = 100)
  private String mimeType;

  @Column(name = "gcs_uri", length = 2048)
  private String gcsUri;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false)
  private ProcessingStatus status;

  @Column(name = "processing_time_ms")
  private Long processingTimeMs;

  @Column(name = "error_code")
  private String errorCode;

  @Column(name = "error_message", length = 2048)
  private String errorMessage;

  @CreationTimestamp
  @Column(name = "created_at", nullable = false, updatable = false)
  private LocalDateTime createdAt;

  @Column(name = "processed_at")
  private LocalDateTime processedAt;

  @OneToOne(mappedBy = "invoiceFile", cascade = CascadeType.ALL, orphanRemoval = true)
  private ProcessedInvoice processedInvoice;

  /**
   * Marks the file as processing started.
   */
  public void startProcessing() {
    this.status = ProcessingStatus.PROCESSING;
  }

  /**
   * Marks the file as successfully processed.
   * 
   * @param processingTimeMs time taken to process in milliseconds
   */
  public void markCompleted(long processingTimeMs) {
    this.status = ProcessingStatus.COMPLETED;
    this.processingTimeMs = processingTimeMs;
    this.processedAt = LocalDateTime.now();
  }

  /**
   * Marks the file as failed with error details.
   * 
   * @param errorCode    error code for the failure
   * @param errorMessage detailed error message
   */
  public void markFailed(String errorCode, String errorMessage) {
    this.status = ProcessingStatus.FAILED;
    this.errorCode = errorCode;
    this.errorMessage = errorMessage;
    this.processedAt = LocalDateTime.now();
  }
}
