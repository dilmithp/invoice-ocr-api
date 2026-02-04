package com.invoiceocr.service.impl;

import com.invoiceocr.service.interfaces.HashGenerator;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.InvalidKeyException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

/**
 * Implementation of HashGenerator for SHA-256 and HMAC operations.
 * 
 * <p>
 * Follows Single Responsibility Principle - only handles hash generation.
 * </p>
 * <p>
 * Follows Liskov Substitution Principle - fully substitutable for HashGenerator
 * interface.
 * </p>
 */
@Service
@Slf4j
public class HashGeneratorImpl implements HashGenerator {

  private static final String SHA256_ALGORITHM = "SHA-256";
  private static final String HMAC_SHA256_ALGORITHM = "HmacSHA256";

  @Override
  public String generateHash(MultipartFile file) {
    try {
      return generateHash(file.getBytes());
    } catch (IOException e) {
      log.error("Error reading file bytes for hash generation", e);
      throw new RuntimeException("Failed to generate hash for file", e);
    }
  }

  @Override
  public String generateHash(byte[] content) {
    try {
      MessageDigest digest = MessageDigest.getInstance(SHA256_ALGORITHM);
      byte[] hashBytes = digest.digest(content);
      return bytesToHex(hashBytes);
    } catch (NoSuchAlgorithmException e) {
      log.error("SHA-256 algorithm not available", e);
      throw new RuntimeException("SHA-256 algorithm not available", e);
    }
  }

  @Override
  public String generateHmac(String content, String secret) {
    try {
      Mac mac = Mac.getInstance(HMAC_SHA256_ALGORITHM);
      SecretKeySpec secretKeySpec = new SecretKeySpec(
          secret.getBytes(StandardCharsets.UTF_8),
          HMAC_SHA256_ALGORITHM);
      mac.init(secretKeySpec);
      byte[] hmacBytes = mac.doFinal(content.getBytes(StandardCharsets.UTF_8));
      return bytesToHex(hmacBytes);
    } catch (NoSuchAlgorithmException | InvalidKeyException e) {
      log.error("Error generating HMAC-SHA256", e);
      throw new RuntimeException("Failed to generate HMAC-SHA256", e);
    }
  }

  @Override
  public boolean verifyHmac(String content, String signature, String secret) {
    String expectedSignature = generateHmac(content, secret);
    return constantTimeEquals(expectedSignature, signature);
  }

  /**
   * Converts byte array to hexadecimal string.
   */
  private String bytesToHex(byte[] bytes) {
    StringBuilder hexString = new StringBuilder();
    for (byte b : bytes) {
      String hex = Integer.toHexString(0xff & b);
      if (hex.length() == 1) {
        hexString.append('0');
      }
      hexString.append(hex);
    }
    return hexString.toString();
  }

  /**
   * Constant-time string comparison to prevent timing attacks.
   */
  private boolean constantTimeEquals(String a, String b) {
    if (a == null || b == null) {
      return false;
    }
    if (a.length() != b.length()) {
      return false;
    }

    int result = 0;
    for (int i = 0; i < a.length(); i++) {
      result |= a.charAt(i) ^ b.charAt(i);
    }
    return result == 0;
  }
}
