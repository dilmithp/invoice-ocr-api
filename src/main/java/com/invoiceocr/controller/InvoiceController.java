package com.invoiceocr.controller;

import com.invoiceocr.model.dto.request.InvoiceProcessRequest;
import com.invoiceocr.model.dto.response.InvoiceProcessResponse;
import com.invoiceocr.service.impl.InvoiceProcessingServiceImpl;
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
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

/**
 * REST controller for single invoice processing.
 * 
 * <p>
 * Follows Single Responsibility Principle - handles invoice processing HTTP
 * endpoints only.
 * </p>
 */
@RestController
@RequestMapping("/api/v1/invoice")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Invoice Processing", description = "Endpoints for processing single invoices")
@SecurityRequirement(name = "bearerAuth")
public class InvoiceController {

  private final InvoiceProcessingServiceImpl invoiceProcessingService;

  @PostMapping(value = "/process", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
  @Operation(summary = "Process single invoice", description = "Uploads and processes a single invoice file using OCR and AI categorization")
  @ApiResponses(value = {
      @ApiResponse(responseCode = "200", description = "Invoice processed successfully", content = @Content(schema = @Schema(implementation = InvoiceProcessResponse.class))),
      @ApiResponse(responseCode = "400", description = "Invalid file format or validation error"),
      @ApiResponse(responseCode = "401", description = "Unauthorized"),
      @ApiResponse(responseCode = "429", description = "Rate limit exceeded"),
      @ApiResponse(responseCode = "500", description = "Processing error")
  })
  public ResponseEntity<InvoiceProcessResponse> processInvoice(
      @Parameter(description = "Invoice file (PDF, JPEG, or PNG)", required = true) @RequestParam("file") MultipartFile file,

      @Parameter(description = "Extract line items from invoice") @RequestParam(value = "extract_line_items", defaultValue = "true") boolean extractLineItems,

      @Parameter(description = "Categorize line items using AI") @RequestParam(value = "categorize_items", defaultValue = "true") boolean categorizeItems,

      @Parameter(description = "Invoice language code") @RequestParam(value = "language", defaultValue = "en") String language) {
    log.info("Received invoice processing request - fileName: {}, size: {} bytes",
        file.getOriginalFilename(), file.getSize());

    InvoiceProcessRequest request = InvoiceProcessRequest.builder()
        .file(file)
        .extractLineItems(extractLineItems)
        .categorizeItems(categorizeItems)
        .language(language)
        .build();

    InvoiceProcessResponse response = invoiceProcessingService.processSingleInvoice(request);

    log.info("Invoice processed - jobId: {}, status: {}, timeMs: {}",
        response.getJobId(), response.getStatus(), response.getProcessingTimeMs());

    return ResponseEntity.ok(response);
  }
}
