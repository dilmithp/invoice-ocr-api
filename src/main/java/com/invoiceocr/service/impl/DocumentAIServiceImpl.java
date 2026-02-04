package com.invoiceocr.service.impl;

import com.google.cloud.documentai.v1.*;
import com.google.protobuf.ByteString;
import com.invoiceocr.service.interfaces.OcrProcessor;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.retry.annotation.Backoff;
import org.springframework.retry.annotation.Retryable;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

/**
 * Implementation of OcrProcessor using Google Document AI.
 * 
 * <p>
 * Follows Single Responsibility Principle - only handles Google Document AI
 * operations.
 * </p>
 * <p>
 * Follows Liskov Substitution Principle - fully substitutable for OcrProcessor
 * interface.
 * </p>
 */
@Service
@Slf4j
public class DocumentAIServiceImpl implements OcrProcessor {

  @Value("${google.cloud.document-ai.processor-name}")
  private String processorName;

  @Value("${google.cloud.document-ai.timeout-seconds:60}")
  private int timeoutSeconds;

  private DocumentProcessorServiceClient client;

  @PostConstruct
  public void init() {
    try {
      this.client = DocumentProcessorServiceClient.create();
      log.info("Document AI client initialized with processor: {}", processorName);
    } catch (IOException e) {
      log.error("Failed to initialize Document AI client", e);
      throw new RuntimeException("Failed to initialize Document AI client", e);
    }
  }

  @PreDestroy
  public void cleanup() {
    if (client != null) {
      client.close();
      log.info("Document AI client closed");
    }
  }

  @Override
  @Retryable(retryFor = { Exception.class }, maxAttempts = 3, backoff = @Backoff(delay = 2000, multiplier = 2))
  public OcrResult processDocument(byte[] fileBytes, String mimeType) {
    log.info("Processing document with Document AI, size: {} bytes, type: {}",
        fileBytes.length, mimeType);

    try {
      ProcessRequest request = ProcessRequest.newBuilder()
          .setName(processorName)
          .setRawDocument(RawDocument.newBuilder()
              .setContent(ByteString.copyFrom(fileBytes))
              .setMimeType(mimeType)
              .build())
          .build();

      ProcessResponse response = client.processDocument(request);
      Document document = response.getDocument();

      return parseDocumentResponse(document);

    } catch (Exception e) {
      log.error("Error processing document with Document AI: {}", e.getMessage(), e);
      throw new RuntimeException("Document AI processing failed: " + e.getMessage(), e);
    }
  }

  /**
   * Parses the Document AI response and extracts relevant data.
   */
  private OcrResult parseDocumentResponse(Document document) {
    Map<String, Object> extractedData = new HashMap<>();
    double totalConfidence = 0.0;
    int entityCount = 0;

    // Extract entities from the document
    for (Document.Entity entity : document.getEntitiesList()) {
      String type = normalizeEntityType(entity.getType());
      String value = entity.getMentionText().trim();
      double confidence = entity.getConfidence();

      // Handle nested entities (like vendor address components)
      if (entity.getPropertiesCount() > 0) {
        Map<String, Object> properties = new HashMap<>();
        for (Document.Entity property : entity.getPropertiesList()) {
          properties.put(
              normalizeEntityType(property.getType()),
              property.getMentionText().trim());
        }
        extractedData.put(type, properties);
      } else {
        extractedData.put(type, value);
      }

      totalConfidence += confidence;
      entityCount++;

      log.debug("Extracted entity - Type: {}, Value: {}, Confidence: {:.2f}",
          type, truncateForLog(value), confidence);
    }

    double avgConfidence = entityCount > 0 ? totalConfidence / entityCount : 0.0;
    String rawText = document.getText();

    log.info("Document AI extraction complete - {} entities, avg confidence: {:.2f}",
        entityCount, avgConfidence);

    return new OcrResult(extractedData, rawText, avgConfidence);
  }

  /**
   * Normalizes entity type names to snake_case.
   */
  private String normalizeEntityType(String type) {
    return type.toLowerCase()
        .replace("/", "_")
        .replace("-", "_")
        .replace(" ", "_");
  }

  /**
   * Truncates a string for logging purposes.
   */
  private String truncateForLog(String value) {
    if (value == null)
      return "null";
    return value.length() > 50 ? value.substring(0, 50) + "..." : value;
  }
}
