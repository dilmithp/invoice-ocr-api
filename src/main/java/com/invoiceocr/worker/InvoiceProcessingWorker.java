package com.invoiceocr.worker;

import com.invoiceocr.model.dto.request.InvoiceProcessRequest;
import com.invoiceocr.model.dto.response.InvoiceProcessResponse;
import com.invoiceocr.model.entity.BatchJob;
import com.invoiceocr.model.entity.InvoiceFile;
import com.invoiceocr.model.enums.ProcessingStatus;
import com.invoiceocr.repository.BatchJobRepository;
import com.invoiceocr.repository.InvoiceFileRepository;
import com.invoiceocr.service.impl.BatchProcessingServiceImpl;
import com.invoiceocr.service.impl.InvoiceProcessingServiceImpl;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * Async worker for processing invoice batches.
 * 
 * <p>
 * Follows Single Responsibility Principle - handles async batch processing
 * only.
 * </p>
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class InvoiceProcessingWorker {

  private final InvoiceProcessingServiceImpl invoiceProcessingService;
  private final BatchJobRepository batchJobRepository;
  private final InvoiceFileRepository invoiceFileRepository;
  private final TransactionTemplate transactionTemplate;

  // Note: BatchProcessingServiceImpl will be injected via setter to avoid
  // circular dependency
  private BatchProcessingServiceImpl batchProcessingService;

  public void setBatchProcessingService(BatchProcessingServiceImpl batchProcessingService) {
    this.batchProcessingService = batchProcessingService;
  }

  /**
   * Processes a batch of invoices asynchronously.
   * 
   * @param batchJob the batch job to process
   * @param files    the list of files to process
   */
  @Async("invoiceProcessingExecutor")
  public void processBatch(BatchJob batchJob, List<MultipartFile> files) {
    log.info("Starting batch processing - batchId: {}, files: {}",
        batchJob.getBatchId(), files.size());

    // Update batch status to processing
    batchJob.setStatus(ProcessingStatus.PROCESSING);
    batchJob.setStartedAt(LocalDateTime.now());
    batchJobRepository.save(batchJob);

    List<InvoiceFile> invoiceFiles = batchJob.getInvoiceFiles();

    // Process each file
    for (int i = 0; i < files.size(); i++) {
      MultipartFile file = files.get(i);
      InvoiceFile invoiceFile = invoiceFiles.get(i);

      try {
        processFile(batchJob, invoiceFile, file);
      } catch (Exception e) {
        log.error("Error processing file in batch - fileId: {}, error: {}",
            invoiceFile.getFileId(), e.getMessage(), e);
        markFileFailed(batchJob, invoiceFile, "processing_error", e.getMessage());
      }
    }

    // Update batch status
    completeBatch(batchJob);
  }

  /**
   * Processes a single file within a batch.
   */
  protected void processFile(BatchJob batchJob, InvoiceFile invoiceFile, MultipartFile file) {
    log.debug("Processing file - fileId: {}, fileName: {}",
        invoiceFile.getFileId(), invoiceFile.getFileName());

    // Update file status to processing
    invoiceFile.startProcessing();
    invoiceFileRepository.save(invoiceFile);

    try {
      // Process the invoice
      InvoiceProcessResponse response = invoiceProcessingService.processBatchInvoice(
          invoiceFile,
          file,
          batchJob.getExtractLineItems(),
          batchJob.getCategorizeItems(),
          "en");

      // Update batch counters in a transaction
      transactionTemplate.executeWithoutResult(status -> {
        batchJobRepository.incrementCompletedFiles(batchJob.getId());
      });

      batchJob.incrementCompletedFiles();

      log.debug("File processed successfully - fileId: {}, processingTime: {}ms",
          invoiceFile.getFileId(), response.getProcessingTimeMs());

    } catch (Exception e) {
      log.error("Failed to process file - fileId: {}, error: {}",
          invoiceFile.getFileId(), e.getMessage());
      markFileFailed(batchJob, invoiceFile, "processing_error", e.getMessage());
    }
  }

  /**
   * Marks a file as failed and updates batch counters.
   */
  protected void markFileFailed(BatchJob batchJob, InvoiceFile invoiceFile,
      String errorCode, String errorMessage) {

    invoiceFile.markFailed(errorCode, truncateMessage(errorMessage, 2000));
    invoiceFileRepository.save(invoiceFile);

    transactionTemplate.executeWithoutResult(status -> {
      batchJobRepository.incrementFailedFiles(batchJob.getId());
    });

    batchJob.incrementFailedFiles();
  }

  /**
   * Completes the batch and sends webhook if configured.
   */
  protected void completeBatch(BatchJob batchJob) {
    // Refresh batch from database to get accurate counts
    BatchJob refreshedBatchJob = batchJobRepository.findById(batchJob.getId()).orElse(batchJob);

    // Determine final status
    ProcessingStatus finalStatus;
    if (refreshedBatchJob.getFailedFiles() == 0) {
      finalStatus = ProcessingStatus.COMPLETED;
    } else if (refreshedBatchJob.getCompletedFiles() == 0) {
      finalStatus = ProcessingStatus.FAILED;
    } else {
      finalStatus = ProcessingStatus.PARTIAL_SUCCESS;
    }

    refreshedBatchJob.setStatus(finalStatus);
    refreshedBatchJob.setCompletedAt(LocalDateTime.now());
    batchJobRepository.save(refreshedBatchJob);

    log.info("Batch processing completed - batchId: {}, status: {}, completed: {}, failed: {}",
        refreshedBatchJob.getBatchId(), finalStatus, refreshedBatchJob.getCompletedFiles(),
        refreshedBatchJob.getFailedFiles());

    // Send webhook notification
    if (batchProcessingService != null) {
      try {
        batchProcessingService.sendBatchCompletionWebhook(refreshedBatchJob);
      } catch (Exception e) {
        log.error("Failed to send webhook for batch: {}", refreshedBatchJob.getBatchId(), e);
      }
    }
  }

  /**
   * Truncates a message to the specified length.
   */
  private String truncateMessage(String message, int maxLength) {
    if (message == null)
      return null;
    return message.length() > maxLength ? message.substring(0, maxLength) : message;
  }
}
