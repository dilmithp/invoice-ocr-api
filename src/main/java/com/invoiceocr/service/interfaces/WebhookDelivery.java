package com.invoiceocr.service.interfaces;

import com.invoiceocr.model.dto.response.WebhookPayload;

/**
 * Interface for webhook delivery operations.
 * 
 * <p>
 * Follows Interface Segregation Principle - focused solely on webhook
 * operations.
 * </p>
 * <p>
 * Follows Single Responsibility Principle - only handles webhook delivery.
 * </p>
 */
public interface WebhookDelivery {

  /**
   * Sends a webhook notification to the client.
   * 
   * @param callbackUrl the URL to send the webhook to
   * @param payload     the webhook payload
   * @param secret      the secret for signing the payload
   * @return true if delivery was successful
   */
  boolean sendWebhook(String callbackUrl, WebhookPayload payload, String secret);

  /**
   * Sends a webhook with retry logic.
   * 
   * @param callbackUrl the URL to send the webhook to
   * @param payload     the webhook payload
   * @param secret      the secret for signing the payload
   * @param maxRetries  maximum number of retry attempts
   * @return DeliveryResult containing status and details
   */
  DeliveryResult sendWithRetry(String callbackUrl, WebhookPayload payload,
      String secret, int maxRetries);

  /**
   * Result of webhook delivery attempt.
   */
  record DeliveryResult(
      boolean successful,
      int attemptCount,
      int statusCode,
      String errorMessage) {
    public static DeliveryResult success(int attempts, int statusCode) {
      return new DeliveryResult(true, attempts, statusCode, null);
    }

    public static DeliveryResult failure(int attempts, String error) {
      return new DeliveryResult(false, attempts, 0, error);
    }
  }
}
