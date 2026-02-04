package com.invoiceocr.model.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.*;

import java.util.List;

/**
 * DTO representing extracted invoice data.
 * 
 * <p>
 * Follows Single Responsibility Principle - carries invoice data only.
 * </p>
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class InvoiceData {

  @JsonProperty("invoice_metadata")
  private InvoiceMetadata invoiceMetadata;

  @JsonProperty("line_items")
  private List<LineItemData> lineItems;

  @JsonProperty("confidence_scores")
  private ConfidenceScores confidenceScores;

  @JsonProperty("requires_review")
  private Boolean requiresReview;
}
