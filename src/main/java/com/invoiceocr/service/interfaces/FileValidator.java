package com.invoiceocr.service.interfaces;

import org.springframework.web.multipart.MultipartFile;

/**
 * Interface for file validation operations.
 * 
 * <p>
 * Follows Interface Segregation Principle - focused solely on validation
 * operations.
 * </p>
 * <p>
 * Follows Single Responsibility Principle - only handles file validation.
 * </p>
 */
public interface FileValidator {

  /**
   * Validates a file for processing.
   * 
   * @param file the file to validate
   * @throws com.invoiceocr.exception.InvalidFileException if validation fails
   */
  void validate(MultipartFile file);

  /**
   * Checks if the file type is supported.
   * 
   * @param mimeType the MIME type to check
   * @return true if supported
   */
  boolean isSupportedType(String mimeType);

  /**
   * Checks if the file size is within limits.
   * 
   * @param sizeInBytes the file size in bytes
   * @return true if within limits
   */
  boolean isWithinSizeLimit(long sizeInBytes);
}
