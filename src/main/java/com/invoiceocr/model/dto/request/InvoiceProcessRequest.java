package com.invoiceocr.model.dto.request;

import jakarta.validation.constraints.NotNull;
import lombok.*;
import org.springframework.web.multipart.MultipartFile;

/**
 * Request DTO for single invoice processing.
 * 
 * <p>
 * Follows Single Responsibility Principle - carries request data only.
 * </p>
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class InvoiceProcessRequest {

  @NotNull(message = "File is required")
  private MultipartFile file;

  @Builder.Default
  private boolean extractLineItems = true;

  @Builder.Default
  private boolean categorizeItems = true;

  @Builder.Default
  private String language = "en";
}
