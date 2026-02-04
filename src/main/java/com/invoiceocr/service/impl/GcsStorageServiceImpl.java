package com.invoiceocr.service.impl;

import com.google.cloud.storage.*;
import com.invoiceocr.service.interfaces.FileStorage;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.concurrent.TimeUnit;

/**
 * Implementation of FileStorage using Google Cloud Storage.
 * 
 * <p>
 * Follows Single Responsibility Principle - only handles GCS operations.
 * </p>
 * <p>
 * Follows Liskov Substitution Principle - fully substitutable for FileStorage
 * interface.
 * </p>
 */
@Service
@Slf4j
public class GcsStorageServiceImpl implements FileStorage {

  @Value("${google.cloud.storage.bucket-name}")
  private String bucketName;

  @Value("${google.cloud.storage.file-ttl-days:7}")
  private int fileTtlDays;

  private Storage storage;

  @PostConstruct
  public void init() {
    this.storage = StorageOptions.getDefaultInstance().getService();
    log.info("GCS Storage client initialized for bucket: {}", bucketName);
  }

  @Override
  public String uploadFile(MultipartFile file, String identifier) {
    try {
      return uploadFile(
          file.getBytes(),
          file.getOriginalFilename(),
          file.getContentType(),
          identifier);
    } catch (IOException e) {
      log.error("Error reading file bytes: {}", e.getMessage(), e);
      throw new RuntimeException("Failed to read file for upload", e);
    }
  }

  @Override
  public String uploadFile(byte[] fileBytes, String fileName, String mimeType, String identifier) {
    String objectName = buildObjectPath(identifier, fileName);

    BlobId blobId = BlobId.of(bucketName, objectName);
    BlobInfo blobInfo = BlobInfo.newBuilder(blobId)
        .setContentType(mimeType)
        .build();

    try {
      storage.create(blobInfo, fileBytes);
      String gcsUri = String.format("gs://%s/%s", bucketName, objectName);
      log.info("File uploaded to GCS: {}", gcsUri);
      return gcsUri;
    } catch (StorageException e) {
      log.error("Error uploading file to GCS: {}", e.getMessage(), e);
      throw new RuntimeException("Failed to upload file to GCS", e);
    }
  }

  @Override
  public byte[] downloadFile(String uri) {
    String objectName = extractObjectName(uri);
    BlobId blobId = BlobId.of(bucketName, objectName);

    try {
      Blob blob = storage.get(blobId);
      if (blob == null) {
        throw new RuntimeException("File not found: " + uri);
      }
      return blob.getContent();
    } catch (StorageException e) {
      log.error("Error downloading file from GCS: {}", e.getMessage(), e);
      throw new RuntimeException("Failed to download file from GCS", e);
    }
  }

  @Override
  public void deleteFile(String uri) {
    String objectName = extractObjectName(uri);
    BlobId blobId = BlobId.of(bucketName, objectName);

    try {
      boolean deleted = storage.delete(blobId);
      if (deleted) {
        log.info("File deleted from GCS: {}", uri);
      } else {
        log.warn("File not found for deletion: {}", uri);
      }
    } catch (StorageException e) {
      log.error("Error deleting file from GCS: {}", e.getMessage(), e);
      throw new RuntimeException("Failed to delete file from GCS", e);
    }
  }

  @Override
  public boolean exists(String uri) {
    String objectName = extractObjectName(uri);
    BlobId blobId = BlobId.of(bucketName, objectName);

    try {
      Blob blob = storage.get(blobId);
      return blob != null && blob.exists();
    } catch (StorageException e) {
      log.error("Error checking file existence in GCS: {}", e.getMessage(), e);
      return false;
    }
  }

  /**
   * Builds the object path for storage.
   */
  private String buildObjectPath(String identifier, String fileName) {
    // Format: {identifier}/{original_filename}
    String safeFileName = fileName != null ? fileName.replaceAll("[^a-zA-Z0-9._-]", "_") : "file";
    return String.format("%s/%s", identifier, safeFileName);
  }

  /**
   * Extracts the object name from a GCS URI.
   */
  private String extractObjectName(String uri) {
    // gs://bucket-name/path/to/file -> path/to/file
    String prefix = String.format("gs://%s/", bucketName);
    if (uri.startsWith(prefix)) {
      return uri.substring(prefix.length());
    }
    return uri;
  }
}
