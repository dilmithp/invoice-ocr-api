package com.invoiceocr.service.impl;

import com.invoiceocr.exception.ResourceNotFoundException;
import com.invoiceocr.model.dto.request.BatchProcessRequest;
import com.invoiceocr.model.dto.response.*;
import com.invoiceocr.model.entity.BatchJob;
import com.invoiceocr.model.entity.InvoiceFile;
import com.invoiceocr.model.enums.ProcessingStatus;
import com.invoiceocr.repository.BatchJobRepository;
import com.invoiceocr.repository.InvoiceFileRepository;
import com.invoiceocr.service.interfaces.FileValidator;
import com.invoiceocr.service.interfaces.HashGenerator;
import com.invoiceocr.service.interfaces.WebhookDelivery;
import com.invoiceocr.worker.InvoiceProcessingWorker;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Service for batch invoice processing operations.
 * 
 * <p>
 * Follows Single Responsibility Principle - manages batch processing
 * operations.
 * </p>
 * <p>
 * Follows Dependency Inversion Principle - depends on abstractions.
 * </p>
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class BatchProcessingServiceImpl {

  private final BatchJobRepository batchJobRepository;
  private final InvoiceFileRepository invoiceFileRepository;
  private final FileValidator fileValidator;
  private final HashGenerator hashGenerator;
  private final InvoiceProcessingWorker processingWorker;
  private final WebhookDelivery webhookDelivery;

  private static final int ESTIMATED_SECONDS_PER_FILE = 6;

  /**
   * Creates a new batch processing job.
   * 
   * @param request  the batch processing request
   * @param clientId the client ID making the request
   * @return BatchCreateResponse with batch details
   */
  @Transactional
  public BatchCreateResponse createBatch(BatchProcessRequest request, String clientId) {
    String batchId = UUID.randomUUID().toString();
    log.info("Creating batch job - batchId: {}, files: {}, clientId: {}",
        batchId, request.getFiles().size(), clientId);

    // Validate all files first
    for (MultipartFile file : request.getFiles()) {
      fileValidator.validate(file);
    }

    // Calculate estimated completion time
    int totalFiles = request.getFiles().size();
    LocalDateTime estimatedCompletion = LocalDateTime.now()
        .plusSeconds((long) totalFiles * ESTIMATED_SECONDS_PER_FILE);

    // Create batch job
    BatchJob batchJob = BatchJob.builder()
        .batchId(batchId)
        .clientId(clientId)
        .status(ProcessingStatus.QUEUED)
        .totalFiles(totalFiles)
        .callbackUrl(request.getCallbackUrl())
        .webhookSecret(request.getWebhookSecret())
        .extractLineItems(request.isExtractLineItems())
        .categorizeItems(request.isCategorizeItems())
        .estimatedCompletion(estimatedCompletion)
        .build();

    batchJob = batchJobRepository.save(batchJob);

    // Create invoice file records and queue for processing
    List<InvoiceFile> invoiceFiles = new ArrayList<>();
    for (MultipartFile file : request.getFiles()) {
      String fileId = UUID.randomUUID().toString();
      String fileHash = hashGenerator.generateHash(file);

      InvoiceFile invoiceFile = InvoiceFile.builder()
          .fileId(fileId)
          .batchJob(batchJob)
          .fileName(file.getOriginalFilename())
          .fileHash(fileHash)
          .fileSizeBytes(file.getSize())
          .mimeType(file.getContentType())
          .status(ProcessingStatus.QUEUED)
          .build();

      invoiceFiles.add(invoiceFile);
    }

    invoiceFileRepository.saveAll(invoiceFiles);
    batchJob.setInvoiceFiles(invoiceFiles);

    // Convert to byte array files for async processing to avoid stream closure
    List<MultipartFile> safeFiles = new ArrayList<>();
    try {
      for (MultipartFile file : request.getFiles()) {
        safeFiles.add(new com.invoiceocr.util.ByteArrayMultipartFile(
            file.getName(),
            file.getOriginalFilename(),
            file.getContentType(),
            file.getBytes()));
      }
    } catch (java.io.IOException e) {
      throw new RuntimeException("Failed to read file content for async processing", e);
    }

    // Final variable for use in inner class
    final BatchJob jobForAsync = batchJob;

    // Start async processing after transaction commit to ensure data is visible
    org.springframework.transaction.support.TransactionSynchronizationManager.registerSynchronization(
        new org.springframework.transaction.support.TransactionSynchronization() {
          @Override
          public void afterCommit() {
            try {
              processingWorker.processBatch(jobForAsync, safeFiles);
            } catch (Exception e) {
              log.error("Failed to submit batch job for processing", e);
            }
          }
        });

    log.info("Batch job created - batchId: {}, totalFiles: {}", batchId, totalFiles);
    return BatchCreateResponse.queued(batchId, totalFiles, estimatedCompletion);
  }

  /**
   * Gets the status of a batch job.
   * 
   * @param batchId the batch ID
   * @return BatchStatusResponse with current status
   */
  public BatchStatusResponse getBatchStatus(String batchId) {
    BatchJob batchJob = batchJobRepository.findByBatchId(batchId)
        .orElseThrow(() -> new ResourceNotFoundException("Batch not found: " + batchId));

    int processing = (int) invoiceFileRepository.countByBatchJobIdAndStatus(
        batchJob.getId(), ProcessingStatus.PROCESSING);
    int queued = (int) invoiceFileRepository.countByBatchJobIdAndStatus(
        batchJob.getId(), ProcessingStatus.QUEUED);

    return BatchStatusResponse.builder()
        .batchId(batchId)
        .status(batchJob.getStatus().getValue())
        .totalFiles(batchJob.getTotalFiles())
        .completed(batchJob.getCompletedFiles())
        .processing(processing)
        .failed(batchJob.getFailedFiles())
        .queued(queued)
        .progressPercentage(batchJob.getProgressPercentage())
        .startedAt(batchJob.getStartedAt())
        .estimatedCompletion(batchJob.getEstimatedCompletion())
        .completedAt(batchJob.getCompletedAt())
        .build();
  }

  /**
   * Gets batch results with pagination.
   * 
   * @param batchId      the batch ID
   * @param page         the page number
   * @param perPage      items per page
   * @param statusFilter filter by status (all, success, failed)
   * @return BatchResultsResponse with results
   */
  public BatchResultsResponse getBatchResults(String batchId, int page, int perPage, String statusFilter) {
    BatchJob batchJob = batchJobRepository.findByBatchId(batchId)
        .orElseThrow(() -> new ResourceNotFoundException("Batch not found: " + batchId));

    Pageable pageable = PageRequest.of(page - 1, perPage);
    Page<InvoiceFile> invoiceFilesPage;

    if ("success".equalsIgnoreCase(statusFilter)) {
      invoiceFilesPage = invoiceFileRepository.findByBatchJobIdAndStatus(
          batchJob.getId(), ProcessingStatus.COMPLETED, pageable);
    } else if ("failed".equalsIgnoreCase(statusFilter)) {
      invoiceFilesPage = invoiceFileRepository.findByBatchJobIdAndStatus(
          batchJob.getId(), ProcessingStatus.FAILED, pageable);
    } else {
      invoiceFilesPage = invoiceFileRepository.findByBatchJobId(batchJob.getId(), pageable);
    }

    List<FileResult> results = invoiceFilesPage.getContent().stream()
        .map(this::mapToFileResult)
        .toList();

    BatchSummary summary = BatchSummary.builder()
        .total(batchJob.getTotalFiles())
        .successful(batchJob.getCompletedFiles())
        .failed(batchJob.getFailedFiles())
        .build();

    PaginationInfo pagination = PaginationInfo.of(page, perPage, (int) invoiceFilesPage.getTotalElements());

    return BatchResultsResponse.builder()
        .batchId(batchId)
        .status(batchJob.getStatus().getValue())
        .summary(summary)
        .results(results)
        .pagination(pagination)
        .build();
  }

  /**
   * Gets a single file result from a batch.
   * 
   * @param batchId the batch ID
   * @param fileId  the file ID
   * @return FileResult for the specific file
   */
  public FileResult getFileResult(String batchId, String fileId) {
    InvoiceFile invoiceFile = invoiceFileRepository.findByBatchIdAndFileId(batchId, fileId)
        .orElseThrow(() -> new ResourceNotFoundException(
            "File not found: " + fileId + " in batch: " + batchId));

    return mapToFileResult(invoiceFile);
  }

  /**
   * Sends webhook notification for completed batch.
   * 
   * @param batchJob the completed batch job
   */
  public void sendBatchCompletionWebhook(BatchJob batchJob) {
    if (batchJob.getCallbackUrl() == null || batchJob.getCallbackUrl().isBlank()) {
      log.debug("No callback URL configured for batch: {}", batchJob.getBatchId());
      return;
    }

    WebhookPayload payload = WebhookPayload.builder()
        .batchId(batchJob.getBatchId())
        .status(batchJob.getStatus().getValue())
        .summary(WebhookPayload.WebhookSummary.builder()
            .total(batchJob.getTotalFiles())
            .successful(batchJob.getCompletedFiles())
            .failed(batchJob.getFailedFiles())
            .processingTimeSeconds(calculateProcessingSeconds(batchJob))
            .build())
        .resultsUrl("/api/v1/invoice/batch/" + batchJob.getBatchId() + "/results")
        .completedAt(batchJob.getCompletedAt())
        .build();

    String secret = batchJob.getWebhookSecret() != null ? batchJob.getWebhookSecret() : "";
    WebhookDelivery.DeliveryResult result = webhookDelivery.sendWithRetry(
        batchJob.getCallbackUrl(), payload, secret, 3);

    if (result.successful()) {
      log.info("Webhook delivered for batch: {}", batchJob.getBatchId());
    } else {
      log.error("Webhook delivery failed for batch: {} - {}",
          batchJob.getBatchId(), result.errorMessage());
    }
  }

  /**
   * Maps InvoiceFile to FileResult DTO.
   */
  private FileResult mapToFileResult(InvoiceFile invoiceFile) {
    FileResult.FileResultBuilder builder = FileResult.builder()
        .fileId(invoiceFile.getFileId())
        .fileName(invoiceFile.getFileName())
        .status(invoiceFile.getStatus().getValue())
        .processingTimeMs(invoiceFile.getProcessingTimeMs());

    if (invoiceFile.getStatus() == ProcessingStatus.COMPLETED &&
        invoiceFile.getProcessedInvoice() != null) {
      builder.data(mapToInvoiceData(invoiceFile.getProcessedInvoice()));
    }

    if (invoiceFile.getStatus() == ProcessingStatus.FAILED) {
      builder.error(ErrorInfo.builder()
          .code(invoiceFile.getErrorCode())
          .message(invoiceFile.getErrorMessage())
          .build());
    }

    return builder.build();
  }

  /**
   * Maps ProcessedInvoice entity to InvoiceData DTO.
   */
  private InvoiceData mapToInvoiceData(com.invoiceocr.model.entity.ProcessedInvoice entity) {
    return InvoiceData.builder()
        .invoiceMetadata(InvoiceMetadata.builder()
            .invoiceNumber(entity.getInvoiceNumber())
            .invoiceDate(entity.getInvoiceDate() != null ? entity.getInvoiceDate().toString() : null)
            .dueDate(entity.getDueDate() != null ? entity.getDueDate().toString() : null)
            .vendor(VendorInfo.builder()
                .name(entity.getVendorName())
                .address(entity.getVendorAddress())
                .taxId(entity.getVendorTaxId())
                .email(entity.getVendorEmail())
                .phone(entity.getVendorPhone())
                .build())
            .customer(CustomerInfo.builder()
                .name(entity.getCustomerName())
                .address(entity.getCustomerAddress())
                .contact(entity.getCustomerContact())
                .build())
            .amounts(AmountsInfo.builder()
                .subtotal(entity.getSubtotal())
                .tax(entity.getTaxAmount())
                .total(entity.getTotalAmount())
                .currency(entity.getCurrency())
                .build())
            .paymentTerms(entity.getPaymentTerms())
            .build())
        .lineItems(entity.getLineItems().stream()
            .map(item -> LineItemData.builder()
                .lineNumber(item.getLineNumber())
                .description(item.getDescription())
                .quantity(item.getQuantity())
                .unitPrice(item.getUnitPrice())
                .total(item.getTotal())
                .category(item.getCategory())
                .subcategory(item.getSubcategory())
                .taxRate(item.getTaxRate())
                .build())
            .toList())
        .confidenceScores(ConfidenceScores.builder()
            .ocrConfidence(entity.getOcrConfidence() != null ? entity.getOcrConfidence().doubleValue() : null)
            .extractionConfidence(
                entity.getExtractionConfidence() != null ? entity.getExtractionConfidence().doubleValue() : null)
            .categorizationConfidence(
                entity.getCategorizationConfidence() != null ? entity.getCategorizationConfidence().doubleValue()
                    : null)
            .overallConfidence(
                entity.getOverallConfidence() != null ? entity.getOverallConfidence().doubleValue() : null)
            .build())
        .requiresReview(entity.getRequiresReview())
        .build();
  }

  /**
   * Calculates total processing time in seconds.
   */
  private Long calculateProcessingSeconds(BatchJob batchJob) {
    if (batchJob.getStartedAt() == null || batchJob.getCompletedAt() == null) {
      return null;
    }
    return java.time.Duration.between(batchJob.getStartedAt(), batchJob.getCompletedAt()).getSeconds();
  }
}
