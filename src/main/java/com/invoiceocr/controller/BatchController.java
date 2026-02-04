package com.invoiceocr.controller;

import com.invoiceocr.model.dto.request.BatchProcessRequest;
import com.invoiceocr.model.dto.response.*;
import com.invoiceocr.service.impl.BatchProcessingServiceImpl;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * REST controller for batch invoice processing.
 * 
 * <p>
 * Follows Single Responsibility Principle - handles batch processing HTTP
 * endpoints only.
 * </p>
 */
@RestController
@RequestMapping("/api/v1/invoice/batch")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Batch Processing", description = "Endpoints for batch invoice processing")
@SecurityRequirement(name = "bearerAuth")
public class BatchController {

  private final BatchProcessingServiceImpl batchProcessingService;

  @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
  @Operation(summary = "Create batch processing job", description = "Submits multiple invoice files for asynchronous processing")
  @ApiResponses(value = {
      @ApiResponse(responseCode = "202", description = "Batch job created and queued", content = @Content(schema = @Schema(implementation = BatchCreateResponse.class))),
      @ApiResponse(responseCode = "400", description = "Invalid files or parameters"),
      @ApiResponse(responseCode = "401", description = "Unauthorized"),
      @ApiResponse(responseCode = "429", description = "Rate limit exceeded")
  })
  public ResponseEntity<BatchCreateResponse> createBatch(
      @Parameter(description = "Invoice files (PDF, JPEG, or PNG)", required = true) @RequestParam("files") List<MultipartFile> files,

      @Parameter(description = "Webhook URL for completion notification") @RequestParam(value = "callback_url", required = false) String callbackUrl,

      @Parameter(description = "Secret for webhook signature verification") @RequestParam(value = "webhook_secret", required = false) String webhookSecret,

      @Parameter(description = "Extract line items from invoices") @RequestParam(value = "extract_line_items", defaultValue = "true") boolean extractLineItems,

      @Parameter(description = "Categorize line items using AI") @RequestParam(value = "categorize_items", defaultValue = "true") boolean categorizeItems,

      Authentication authentication) {
    String clientId = getClientId(authentication);
    log.info("Received batch processing request - files: {}, clientId: {}", files.size(), clientId);

    BatchProcessRequest request = BatchProcessRequest.builder()
        .files(files)
        .callbackUrl(callbackUrl)
        .webhookSecret(webhookSecret)
        .extractLineItems(extractLineItems)
        .categorizeItems(categorizeItems)
        .build();

    BatchCreateResponse response = batchProcessingService.createBatch(request, clientId);

    log.info("Batch job created - batchId: {}, totalFiles: {}",
        response.getBatchId(), response.getTotalFiles());

    return ResponseEntity.status(HttpStatus.ACCEPTED).body(response);
  }

  @GetMapping("/{batchId}")
  @Operation(summary = "Get batch status", description = "Returns the current status and progress of a batch job")
  @ApiResponses(value = {
      @ApiResponse(responseCode = "200", description = "Batch status retrieved", content = @Content(schema = @Schema(implementation = BatchStatusResponse.class))),
      @ApiResponse(responseCode = "404", description = "Batch not found"),
      @ApiResponse(responseCode = "401", description = "Unauthorized")
  })
  public ResponseEntity<BatchStatusResponse> getBatchStatus(
      @Parameter(description = "Batch job ID", required = true) @PathVariable String batchId) {
    log.debug("Getting batch status - batchId: {}", batchId);
    BatchStatusResponse response = batchProcessingService.getBatchStatus(batchId);
    return ResponseEntity.ok(response);
  }

  @GetMapping("/{batchId}/results")
  @Operation(summary = "Get batch results", description = "Returns paginated results for a completed batch job")
  @ApiResponses(value = {
      @ApiResponse(responseCode = "200", description = "Batch results retrieved", content = @Content(schema = @Schema(implementation = BatchResultsResponse.class))),
      @ApiResponse(responseCode = "404", description = "Batch not found"),
      @ApiResponse(responseCode = "401", description = "Unauthorized")
  })
  public ResponseEntity<BatchResultsResponse> getBatchResults(
      @Parameter(description = "Batch job ID", required = true) @PathVariable String batchId,

      @Parameter(description = "Page number (1-indexed)") @RequestParam(value = "page", defaultValue = "1") int page,

      @Parameter(description = "Results per page (max 100)") @RequestParam(value = "per_page", defaultValue = "50") int perPage,

      @Parameter(description = "Filter by status: all, success, failed") @RequestParam(value = "status_filter", defaultValue = "all") String statusFilter) {
    log.debug("Getting batch results - batchId: {}, page: {}, perPage: {}",
        batchId, page, perPage);

    // Validate pagination
    page = Math.max(1, page);
    perPage = Math.min(100, Math.max(1, perPage));

    BatchResultsResponse response = batchProcessingService.getBatchResults(
        batchId, page, perPage, statusFilter);
    return ResponseEntity.ok(response);
  }

  @GetMapping("/{batchId}/results/{fileId}")
  @Operation(summary = "Get single file result", description = "Returns the processing result for a specific file in a batch")
  @ApiResponses(value = {
      @ApiResponse(responseCode = "200", description = "File result retrieved", content = @Content(schema = @Schema(implementation = FileResult.class))),
      @ApiResponse(responseCode = "404", description = "Batch or file not found"),
      @ApiResponse(responseCode = "401", description = "Unauthorized")
  })
  public ResponseEntity<FileResult> getFileResult(
      @Parameter(description = "Batch job ID", required = true) @PathVariable String batchId,

      @Parameter(description = "File ID", required = true) @PathVariable String fileId) {
    log.debug("Getting file result - batchId: {}, fileId: {}", batchId, fileId);
    FileResult response = batchProcessingService.getFileResult(batchId, fileId);
    return ResponseEntity.ok(response);
  }

  /**
   * Extracts client ID from authentication.
   */
  private String getClientId(Authentication authentication) {
    if (authentication != null && authentication.getName() != null) {
      return authentication.getName();
    }
    return "anonymous";
  }
}
