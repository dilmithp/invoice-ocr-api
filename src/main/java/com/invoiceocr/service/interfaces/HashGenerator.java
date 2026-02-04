package com.invoiceocr.service.interfaces;

import org.springframework.web.multipart.MultipartFile;

/**
 * Interface for file hash generation operations.
 * 
 * <p>
 * Follows Interface Segregation Principle - focused solely on hash operations.
 * </p>
 * <p>
 * Follows Single Responsibility Principle - only handles hash generation.
 * </p>
 */
public interface HashGenerator {

  /**
   * Generates SHA-256 hash for a file.
   * 
   * @param file the file to hash
   * @return the SHA-256 hash as hex string
   */
  String generateHash(MultipartFile file);

  /**
   * Generates SHA-256 hash for byte content.
   * 
   * @param content the content to hash
   * @return the SHA-256 hash as hex string
   */
  String generateHash(byte[] content);

  /**
   * Generates HMAC-SHA256 signature.
   * 
   * @param content the content to sign
   * @param secret  the secret key
   * @return the HMAC-SHA256 signature as hex string
   */
  String generateHmac(String content, String secret);

  /**
   * Verifies an HMAC-SHA256 signature.
   * 
   * @param content   the content that was signed
   * @param signature the signature to verify
   * @param secret    the secret key
   * @return true if signature is valid
   */
  boolean verifyHmac(String content, String signature, String secret);
}
