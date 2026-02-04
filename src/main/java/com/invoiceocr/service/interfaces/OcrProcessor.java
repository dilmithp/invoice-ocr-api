package com.invoiceocr.service.interfaces;

import com.invoiceocr.model.dto.response.InvoiceData;

import java.util.Map;

/**
 * Interface for OCR document processing.
 * 
 * <p>
 * Follows Interface Segregation Principle - focused solely on OCR operations.
 * </p>
 * <p>
 * Follows Dependency Inversion Principle - high-level modules depend on this
 * abstraction.
 * </p>
 */
public interface OcrProcessor {

  /**
   * Processes a document and extracts raw OCR data.
   * 
   * @param fileBytes the file content as bytes
   * @param mimeType  the MIME type of the file
   * @return OcrResult containing extracted data and confidence scores
   */
  OcrResult processDocument(byte[] fileBytes, String mimeType);

  /**
   * Result object for OCR processing.
   */
  record OcrResult(
      Map<String, Object> extractedData,
      String rawText,
      double confidence) {
  }
}
