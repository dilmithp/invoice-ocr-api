package com.invoiceocr.service.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.invoiceocr.model.dto.response.WebhookPayload;
import com.invoiceocr.service.interfaces.HashGenerator;
import com.invoiceocr.service.interfaces.WebhookDelivery;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

/**
 * Implementation of WebhookDelivery for sending webhook notifications.
 * 
 * <p>
 * Follows Single Responsibility Principle - only handles webhook delivery.
 * </p>
 * <p>
 * Follows Liskov Substitution Principle - fully substitutable for
 * WebhookDelivery interface.
 * </p>
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class WebhookDeliveryImpl implements WebhookDelivery {

  private final HashGenerator hashGenerator;
  private final ObjectMapper objectMapper;
  private final RestTemplate restTemplate = new RestTemplate();

  private static final String SIGNATURE_HEADER = "X-Webhook-Signature";
  private static final int DEFAULT_MAX_RETRIES = 3;
  private static final long INITIAL_RETRY_DELAY_MS = 1000;

  @Override
  public boolean sendWebhook(String callbackUrl, WebhookPayload payload, String secret) {
    DeliveryResult result = sendWithRetry(callbackUrl, payload, secret, 1);
    return result.successful();
  }

  @Override
  public DeliveryResult sendWithRetry(String callbackUrl, WebhookPayload payload,
      String secret, int maxRetries) {
    int attempts = 0;
    long delayMs = INITIAL_RETRY_DELAY_MS;

    while (attempts < maxRetries) {
      attempts++;
      log.info("Webhook delivery attempt {} to: {}", attempts, callbackUrl);

      try {
        String jsonPayload = objectMapper.writeValueAsString(payload);
        String signature = hashGenerator.generateHmac(jsonPayload, secret);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set(SIGNATURE_HEADER, signature);

        HttpEntity<String> request = new HttpEntity<>(jsonPayload, headers);

        ResponseEntity<String> response = restTemplate.exchange(
            callbackUrl,
            HttpMethod.POST,
            request,
            String.class);

        int statusCode = response.getStatusCode().value();

        if (response.getStatusCode().is2xxSuccessful()) {
          log.info("Webhook delivered successfully to: {}, status: {}", callbackUrl, statusCode);
          return DeliveryResult.success(attempts, statusCode);
        }

        log.warn("Webhook delivery failed with status: {}", statusCode);

      } catch (RestClientException e) {
        log.warn("Webhook delivery attempt {} failed: {}", attempts, e.getMessage());
      } catch (Exception e) {
        log.error("Unexpected error during webhook delivery: {}", e.getMessage(), e);
      }

      // Wait before retry with exponential backoff
      if (attempts < maxRetries) {
        try {
          Thread.sleep(delayMs);
          delayMs *= 2; // Exponential backoff
        } catch (InterruptedException e) {
          Thread.currentThread().interrupt();
          return DeliveryResult.failure(attempts, "Interrupted during retry wait");
        }
      }
    }

    log.error("Webhook delivery failed after {} attempts to: {}", attempts, callbackUrl);
    return DeliveryResult.failure(attempts, "Max retry attempts exceeded");
  }
}
