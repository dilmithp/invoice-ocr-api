package com.invoiceocr.model.entity;

import com.invoiceocr.model.enums.ProcessingStatus;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Entity representing a batch job for processing multiple invoices.
 * 
 * <p>
 * Follows Single Responsibility Principle - manages batch job data only.
 * </p>
 */
@Entity
@Table(name = "batch_jobs", indexes = {
    @Index(name = "idx_batch_jobs_batch_id", columnList = "batchId"),
    @Index(name = "idx_batch_jobs_status", columnList = "status"),
    @Index(name = "idx_batch_jobs_created_at", columnList = "createdAt")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BatchJob {

  @Id
  @GeneratedValue(strategy = GenerationType.UUID)
  private UUID id;

  @Column(name = "batch_id", unique = true, nullable = false)
  private String batchId;

  @Column(name = "client_id", nullable = false)
  private String clientId;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false)
  private ProcessingStatus status;

  @Column(name = "total_files", nullable = false)
  private Integer totalFiles;

  @Column(name = "completed_files")
  @Builder.Default
  private Integer completedFiles = 0;

  @Column(name = "failed_files")
  @Builder.Default
  private Integer failedFiles = 0;

  @Column(name = "callback_url", length = 2048)
  private String callbackUrl;

  @Column(name = "webhook_secret")
  private String webhookSecret;

  @Column(name = "extract_line_items")
  @Builder.Default
  private Boolean extractLineItems = true;

  @Column(name = "categorize_items")
  @Builder.Default
  private Boolean categorizeItems = true;

  @CreationTimestamp
  @Column(name = "created_at", nullable = false, updatable = false)
  private LocalDateTime createdAt;

  @Column(name = "started_at")
  private LocalDateTime startedAt;

  @Column(name = "completed_at")
  private LocalDateTime completedAt;

  @Column(name = "estimated_completion")
  private LocalDateTime estimatedCompletion;

  @OneToMany(mappedBy = "batchJob", cascade = CascadeType.ALL, orphanRemoval = true)
  @Builder.Default
  private List<InvoiceFile> invoiceFiles = new ArrayList<>();

  /**
   * Calculates the progress percentage of the batch job.
   * 
   * @return progress percentage (0-100)
   */
  public int getProgressPercentage() {
    if (totalFiles == null || totalFiles == 0) {
      return 0;
    }
    return (int) (((completedFiles + failedFiles) * 100.0) / totalFiles);
  }

  /**
   * Gets the count of currently processing files.
   * 
   * @return number of files currently being processed
   */
  public int getProcessingCount() {
    return totalFiles - completedFiles - failedFiles - getQueuedCount();
  }

  /**
   * Gets the count of queued files.
   * 
   * @return number of files in queue
   */
  public int getQueuedCount() {
    return (int) invoiceFiles.stream()
        .filter(f -> f.getStatus() == ProcessingStatus.QUEUED)
        .count();
  }

  /**
   * Checks if the batch job is fully completed.
   * 
   * @return true if all files are processed
   */
  public boolean isFullyProcessed() {
    return (completedFiles + failedFiles) >= totalFiles;
  }

  /**
   * Increments the completed files count atomically.
   */
  public void incrementCompletedFiles() {
    this.completedFiles++;
  }

  /**
   * Increments the failed files count atomically.
   */
  public void incrementFailedFiles() {
    this.failedFiles++;
  }
}
