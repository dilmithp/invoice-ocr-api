package com.invoiceocr.service.interfaces;

import org.springframework.web.multipart.MultipartFile;

/**
 * Interface for file storage operations.
 * 
 * <p>
 * Follows Interface Segregation Principle - focused solely on storage
 * operations.
 * </p>
 * <p>
 * Follows Dependency Inversion Principle - high-level modules depend on this
 * abstraction.
 * </p>
 */
public interface FileStorage {

  /**
   * Uploads a file to storage.
   * 
   * @param file       the file to upload
   * @param identifier unique identifier for the file
   * @return the storage URI of the uploaded file
   */
  String uploadFile(MultipartFile file, String identifier);

  /**
   * Uploads file bytes to storage.
   * 
   * @param fileBytes  the file content as bytes
   * @param fileName   original file name
   * @param mimeType   MIME type of the file
   * @param identifier unique identifier for the file
   * @return the storage URI of the uploaded file
   */
  String uploadFile(byte[] fileBytes, String fileName, String mimeType, String identifier);

  /**
   * Downloads a file from storage.
   * 
   * @param uri the storage URI of the file
   * @return the file content as bytes
   */
  byte[] downloadFile(String uri);

  /**
   * Deletes a file from storage.
   * 
   * @param uri the storage URI of the file
   */
  void deleteFile(String uri);

  /**
   * Checks if a file exists in storage.
   * 
   * @param uri the storage URI of the file
   * @return true if file exists
   */
  boolean exists(String uri);
}
