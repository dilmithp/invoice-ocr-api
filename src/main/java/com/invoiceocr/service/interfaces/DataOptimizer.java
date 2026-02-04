package com.invoiceocr.service.interfaces;

import com.invoiceocr.model.dto.response.InvoiceData;

/**
 * Interface for optimizing and categorizing OCR-extracted data using AI.
 * 
 * <p>
 * Follows Interface Segregation Principle - focused solely on data
 * optimization.
 * </p>
 * <p>
 * Follows Dependency Inversion Principle - high-level modules depend on this
 * abstraction.
 * </p>
 */
public interface DataOptimizer {

  /**
   * Optimizes OCR data and categorizes line items using AI.
   * 
   * @param ocrResult the raw OCR result to optimize
   * @param options   processing options
   * @return InvoiceData with optimized and categorized data
   */
  InvoiceData optimizeAndCategorize(OcrProcessor.OcrResult ocrResult, ProcessingOptions options);

  /**
   * Processing options for data optimization.
   */
  record ProcessingOptions(
      boolean extractLineItems,
      boolean categorizeItems,
      String language) {
    public static ProcessingOptions defaults() {
      return new ProcessingOptions(true, true, "en");
    }
  }
}
