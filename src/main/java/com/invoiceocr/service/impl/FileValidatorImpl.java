package com.invoiceocr.service.impl;

import com.invoiceocr.exception.InvalidFileException;
import com.invoiceocr.service.interfaces.FileValidator;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.util.Set;

/**
 * Implementation of FileValidator for invoice file validation.
 * 
 * <p>
 * Follows Single Responsibility Principle - only handles file validation.
 * </p>
 * <p>
 * Follows Liskov Substitution Principle - fully substitutable for FileValidator
 * interface.
 * </p>
 */
@Service
@Slf4j
public class FileValidatorImpl implements FileValidator {

  private static final Set<String> SUPPORTED_MIME_TYPES = Set.of(
      "application/pdf",
      "image/jpeg",
      "image/jpg",
      "image/png");

  @Value("${spring.servlet.multipart.max-file-size:20MB}")
  private String maxFileSizeConfig;

  private static final long MAX_FILE_SIZE_BYTES = 20 * 1024 * 1024; // 20MB

  @Override
  public void validate(MultipartFile file) {
    if (file == null || file.isEmpty()) {
      throw new InvalidFileException("File is required and cannot be empty");
    }

    String fileName = file.getOriginalFilename();
    if (fileName == null || fileName.isBlank()) {
      throw new InvalidFileException("File name is required");
    }

    String contentType = file.getContentType();
    if (!isSupportedType(contentType)) {
      throw new InvalidFileException(
          "Invalid file type: " + contentType + ". Only PDF, JPEG, and PNG are supported");
    }

    if (!isWithinSizeLimit(file.getSize())) {
      throw new InvalidFileException(
          "File size exceeds the maximum limit of 20MB. File size: " + formatFileSize(file.getSize()));
    }

    log.debug("File validated successfully: {}, type: {}, size: {}",
        fileName, contentType, formatFileSize(file.getSize()));
  }

  @Override
  public boolean isSupportedType(String mimeType) {
    if (mimeType == null) {
      return false;
    }
    return SUPPORTED_MIME_TYPES.contains(mimeType.toLowerCase());
  }

  @Override
  public boolean isWithinSizeLimit(long sizeInBytes) {
    return sizeInBytes > 0 && sizeInBytes <= MAX_FILE_SIZE_BYTES;
  }

  /**
   * Formats file size in human-readable format.
   */
  private String formatFileSize(long bytes) {
    if (bytes < 1024) {
      return bytes + " B";
    } else if (bytes < 1024 * 1024) {
      return String.format("%.2f KB", bytes / 1024.0);
    } else {
      return String.format("%.2f MB", bytes / (1024.0 * 1024.0));
    }
  }
}
