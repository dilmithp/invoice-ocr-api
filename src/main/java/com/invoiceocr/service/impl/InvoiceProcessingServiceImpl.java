package com.invoiceocr.service.impl;

import com.invoiceocr.exception.ProcessingException;
import com.invoiceocr.model.dto.request.InvoiceProcessRequest;
import com.invoiceocr.model.dto.response.*;
import com.invoiceocr.model.entity.InvoiceFile;
import com.invoiceocr.model.entity.LineItem;
import com.invoiceocr.model.entity.ProcessedInvoice;
import com.invoiceocr.model.enums.ProcessingStatus;
import com.invoiceocr.repository.InvoiceFileRepository;
import com.invoiceocr.repository.ProcessedInvoiceRepository;
import com.invoiceocr.service.interfaces.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDate;
import java.util.*;

/**
 * Main service for processing invoices.
 * 
 * <p>
 * Follows Dependency Inversion Principle - depends on abstractions (interfaces)
 * not concrete implementations.
 * </p>
 * <p>
 * Follows Single Responsibility Principle - orchestrates the invoice processing
 * pipeline.
 * </p>
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class InvoiceProcessingServiceImpl {

  // Injected interfaces (Dependency Inversion Principle)
  private final OcrProcessor ocrProcessor;
  private final DataOptimizer dataOptimizer;
  private final FileStorage fileStorage;
  private final CacheService<String, InvoiceData> cacheService;
  private final FileValidator fileValidator;
  private final HashGenerator hashGenerator;

  // Repositories
  private final InvoiceFileRepository invoiceFileRepository;
  private final ProcessedInvoiceRepository processedInvoiceRepository;

  /**
   * Processes a single invoice file (Stand-alone API).
   * 
   * @param request the processing request
   * @return InvoiceProcessResponse with extracted data
   */
  @Transactional
  public InvoiceProcessResponse processSingleInvoice(InvoiceProcessRequest request) {
    long startTime = System.currentTimeMillis();
    String jobId = UUID.randomUUID().toString();
    MultipartFile file = request.getFile();

    log.info("Processing single invoice - jobId: {}, fileName: {}", jobId, file.getOriginalFilename());

    try {
      // Step 1: Validate file
      fileValidator.validate(file);

      // Step 2: Generate file hash for deduplication
      String fileHash = hashGenerator.generateHash(file);
      log.debug("Generated file hash: {}", fileHash);

      // Step 3: Check cache for existing result
      Optional<InvoiceData> cachedResult = cacheService.get(fileHash);
      if (cachedResult.isPresent()) {
        log.info("Cache hit for file hash: {}", fileHash);
        long processingTime = System.currentTimeMillis() - startTime;
        return InvoiceProcessResponse.cached(jobId, cachedResult.get(), processingTime, fileHash);
      }

      // Step 4: Upload file to storage
      String gcsUri = fileStorage.uploadFile(file, jobId);
      log.debug("File uploaded to: {}", gcsUri);

      // Step 5: Create invoice file record
      InvoiceFile invoiceFile = createInvoiceFileRecord(jobId, file, fileHash, gcsUri);

      // Step 6: Process with OCR and AI (Core Logic)
      return processInvoiceInternal(invoiceFile, file,
          request.isExtractLineItems(), request.isCategorizeItems(), request.getLanguage(), startTime);

    } catch (Exception e) {
      log.error("Error processing invoice - jobId: {}, error: {}", jobId, e.getMessage(), e);
      throw new ProcessingException("Failed to process invoice: " + e.getMessage(), e);
    }
  }

  /**
   * Processes a batch invoice file (Called by Worker).
   * Updates existing invoice file record instead of creating new one.
   * 
   * @param invoiceFile      existing invoice file entity
   * @param file             the file content
   * @param extractLineItems whether to extract line items
   * @param categorizeItems  whether to categorize items
   * @param language         language code
   * @return InvoiceProcessResponse with extracted data
   */
  @Transactional
  public InvoiceProcessResponse processBatchInvoice(InvoiceFile invoiceFile, MultipartFile file,
      boolean extractLineItems, boolean categorizeItems, String language) {
    long startTime = System.currentTimeMillis();
    String jobId = invoiceFile.getFileId();

    log.info("Processing batch invoice - jobId: {}, fileName: {}", jobId, file.getOriginalFilename());

    try {
      // Step 1: Validate file
      fileValidator.validate(file);

      // Step 2: Hash already generated in batch creation, but we can verify or skip.
      String fileHash = invoiceFile.getFileHash();

      // Step 3: Check cache
      Optional<InvoiceData> cachedResult = cacheService.get(fileHash);
      if (cachedResult.isPresent()) {
        log.info("Cache hit for file hash: {}", fileHash);
        long processingTime = System.currentTimeMillis() - startTime;

        // Update entity with cached result info
        invoiceFile.markCompleted(processingTime);
        // Note: Linking processed invoice from cache is complex as ProcessedInvoice is
        // an entity.
        // For simplicity in batch + cache hit, we might need to recreate the entity or
        // update logic.
        // Here we just return result, caller updates status.
        // Ideally we should create a ProcessedInvoice copy from Cached data.

        // Let's re-save cached data as entity for consistency
        ProcessedInvoice processedInvoice = saveProcessedInvoice(invoiceFile, cachedResult.get(),
            cachedResult.get().getConfidenceScores());
        invoiceFile.setProcessedInvoice(processedInvoice);
        invoiceFileRepository.save(invoiceFile);

        return InvoiceProcessResponse.cached(jobId, cachedResult.get(), processingTime, fileHash);
      }

      // Step 4: Upload file to storage (if not done)
      String gcsUri = fileStorage.uploadFile(file, jobId);
      invoiceFile.setGcsUri(gcsUri);
      invoiceFileRepository.save(invoiceFile); // Update URI

      // Step 5: Process with OCR and AI (Core Logic)
      return processInvoiceInternal(invoiceFile, file,
          extractLineItems, categorizeItems, language, startTime);

    } catch (Exception e) {
      log.error("Error processing batch invoice - jobId: {}, error: {}", jobId, e.getMessage(), e);
      throw new ProcessingException("Failed to process invoice: " + e.getMessage(), e);
    }
  }

  /**
   * Internal processing logic (OCR -> AI -> Save).
   * Assumes InvoiceFile entity exists and is saved.
   */
  private InvoiceProcessResponse processInvoiceInternal(InvoiceFile invoiceFile, MultipartFile file,
      boolean extractLineItems, boolean categorizeItems, String language, long startTime) throws Exception {

    String jobId = invoiceFile.getFileId();
    String fileHash = invoiceFile.getFileHash();

    // OCR (Google Document AI)
    log.info("Starting OCR processing for job: {}", jobId);
    OcrProcessor.OcrResult ocrResult = ocrProcessor.processDocument(
        file.getBytes(),
        file.getContentType());
    log.info("OCR processing complete, confidence: {}", ocrResult.confidence());

    // AI Optimization (OpenAI)
    log.info("Starting AI optimization for job: {}", jobId);
    DataOptimizer.ProcessingOptions options = new DataOptimizer.ProcessingOptions(
        extractLineItems,
        categorizeItems,
        language);
    InvoiceData invoiceData = dataOptimizer.optimizeAndCategorize(ocrResult, options);
    log.info("AI optimization complete");

    // Calculate Scores
    ConfidenceScores confidenceScores = calculateConfidenceScores(ocrResult, invoiceData);
    invoiceData.setConfidenceScores(confidenceScores);
    invoiceData.setRequiresReview(confidenceScores.getOverallConfidence() < 0.85);

    // Save Processed Invoice
    ProcessedInvoice processedInvoice = saveProcessedInvoice(invoiceFile, invoiceData, confidenceScores);

    // Update Invoice File Status
    long processingTime = System.currentTimeMillis() - startTime;
    invoiceFile.markCompleted(processingTime);
    invoiceFile.setProcessedInvoice(processedInvoice);
    invoiceFileRepository.save(invoiceFile);

    // Cache Result
    cacheService.put(fileHash, invoiceData, Duration.ofDays(30));

    log.info("Invoice processed successfully - jobId: {}, time: {}ms", jobId, processingTime);
    return InvoiceProcessResponse.success(jobId, invoiceData, processingTime, fileHash);
  }

  /**
   * Creates an invoice file record in the database.
   */
  private InvoiceFile createInvoiceFileRecord(String jobId, MultipartFile file,
      String fileHash, String gcsUri) {
    InvoiceFile invoiceFile = InvoiceFile.builder()
        .fileId(jobId)
        .fileName(file.getOriginalFilename())
        .fileHash(fileHash)
        .fileSizeBytes(file.getSize())
        .mimeType(file.getContentType())
        .gcsUri(gcsUri)
        .status(ProcessingStatus.PROCESSING)
        .build();

    return invoiceFileRepository.save(invoiceFile);
  }

  /**
   * Calculates confidence scores for the processed invoice.
   */
  private ConfidenceScores calculateConfidenceScores(OcrProcessor.OcrResult ocrResult,
      InvoiceData invoiceData) {
    double ocrConfidence = ocrResult.confidence();
    double extractionConfidence = calculateExtractionConfidence(invoiceData);
    double categorizationConfidence = calculateCategorizationConfidence(invoiceData);

    return ConfidenceScores.calculate(ocrConfidence, extractionConfidence, categorizationConfidence);
  }

  /**
   * Calculates extraction confidence based on filled fields.
   */
  private double calculateExtractionConfidence(InvoiceData data) {
    int totalFields = 0;
    int filledFields = 0;

    if (data.getInvoiceMetadata() != null) {
      InvoiceMetadata metadata = data.getInvoiceMetadata();

      // Check core fields
      totalFields += 5;
      if (hasValue(metadata.getInvoiceNumber()))
        filledFields++;
      if (hasValue(metadata.getInvoiceDate()))
        filledFields++;
      if (metadata.getVendor() != null && hasValue(metadata.getVendor().getName()))
        filledFields++;
      if (metadata.getAmounts() != null && metadata.getAmounts().getTotal() != null)
        filledFields++;
      if (data.getLineItems() != null && !data.getLineItems().isEmpty())
        filledFields++;
    }

    return totalFields > 0 ? (double) filledFields / totalFields : 0.5;
  }

  /**
   * Calculates categorization confidence based on categorized items.
   */
  private double calculateCategorizationConfidence(InvoiceData data) {
    if (data.getLineItems() == null || data.getLineItems().isEmpty()) {
      return 0.90; // Default for invoices without line items
    }

    long categorizedCount = data.getLineItems().stream()
        .filter(item -> hasValue(item.getCategory()))
        .count();

    return categorizedCount > 0 ? Math.min(0.95, 0.85 + (0.1 * categorizedCount / data.getLineItems().size())) : 0.85;
  }

  /**
   * Saves the processed invoice to the database.
   */
  private ProcessedInvoice saveProcessedInvoice(InvoiceFile invoiceFile,
      InvoiceData data,
      ConfidenceScores scores) {
    ProcessedInvoice.ProcessedInvoiceBuilder builder = ProcessedInvoice.builder()
        .invoiceFile(invoiceFile)
        .ocrConfidence(BigDecimal.valueOf(scores.getOcrConfidence()))
        .extractionConfidence(BigDecimal.valueOf(scores.getExtractionConfidence()))
        .categorizationConfidence(BigDecimal.valueOf(scores.getCategorizationConfidence()))
        .overallConfidence(BigDecimal.valueOf(scores.getOverallConfidence()))
        .requiresReview(scores.getOverallConfidence() < 0.85);

    if (data.getInvoiceMetadata() != null) {
      InvoiceMetadata metadata = data.getInvoiceMetadata();
      builder.invoiceNumber(metadata.getInvoiceNumber());
      builder.invoiceDate(parseDate(metadata.getInvoiceDate()));
      builder.dueDate(parseDate(metadata.getDueDate()));
      builder.paymentTerms(metadata.getPaymentTerms());

      if (metadata.getVendor() != null) {
        builder.vendorName(metadata.getVendor().getName());
        builder.vendorAddress(metadata.getVendor().getAddress());
        builder.vendorTaxId(metadata.getVendor().getTaxId());
        builder.vendorEmail(metadata.getVendor().getEmail());
        builder.vendorPhone(metadata.getVendor().getPhone());
      }

      if (metadata.getCustomer() != null) {
        builder.customerName(metadata.getCustomer().getName());
        builder.customerAddress(metadata.getCustomer().getAddress());
        builder.customerContact(metadata.getCustomer().getContact());
      }

      if (metadata.getAmounts() != null) {
        builder.subtotal(metadata.getAmounts().getSubtotal());
        builder.taxAmount(metadata.getAmounts().getTax());
        builder.totalAmount(metadata.getAmounts().getTotal());
        builder.currency(metadata.getAmounts().getCurrency());
      }
    }

    ProcessedInvoice processedInvoice = builder.build();

    // Add line items
    if (data.getLineItems() != null) {
      for (int i = 0; i < data.getLineItems().size(); i++) {
        LineItemData itemData = data.getLineItems().get(i);
        LineItem lineItem = LineItem.builder()
            .lineNumber(itemData.getLineNumber() != null ? itemData.getLineNumber() : i + 1)
            .description(itemData.getDescription())
            .quantity(itemData.getQuantity())
            .unitPrice(itemData.getUnitPrice())
            .total(itemData.getTotal())
            .category(itemData.getCategory())
            .subcategory(itemData.getSubcategory())
            .taxRate(itemData.getTaxRate())
            .productCode(itemData.getProductCode())
            .unitOfMeasure(itemData.getUnitOfMeasure())
            .build();
        processedInvoice.addLineItem(lineItem);
      }
    }

    return processedInvoiceRepository.save(processedInvoice);
  }

  /**
   * Checks if a string value is non-null and non-empty.
   */
  private boolean hasValue(String value) {
    return value != null && !value.isBlank();
  }

  /**
   * Parses a date string to LocalDate.
   */
  private LocalDate parseDate(String dateString) {
    if (dateString == null || dateString.isBlank()) {
      return null;
    }
    try {
      return LocalDate.parse(dateString);
    } catch (Exception e) {
      log.warn("Could not parse date: {}", dateString);
      return null;
    }
  }
}
