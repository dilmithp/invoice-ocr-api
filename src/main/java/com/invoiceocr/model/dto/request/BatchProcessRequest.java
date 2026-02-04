package com.invoiceocr.model.dto.request;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * Request DTO for batch invoice processing.
 * 
 * <p>
 * Follows Single Responsibility Principle - carries batch request data only.
 * </p>
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BatchProcessRequest {

  @NotEmpty(message = "At least one file is required")
  @Size(max = 100, message = "Maximum 100 files per batch")
  private List<MultipartFile> files;

  private String callbackUrl;

  private String webhookSecret;

  @Builder.Default
  private boolean extractLineItems = true;

  @Builder.Default
  private boolean categorizeItems = true;

  @Builder.Default
  private String language = "en";

  /**
   * Validates if callback URL is provided when webhook secret is present.
   * 
   * @return true if valid
   */
  public boolean isValidWebhookConfig() {
    if (webhookSecret != null && !webhookSecret.isEmpty()) {
      return callbackUrl != null && !callbackUrl.isEmpty();
    }
    return true;
  }
}
