package com.invoiceocr.model.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.*;

/**
 * DTO representing confidence scores for invoice extraction.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ConfidenceScores {

  @JsonProperty("ocr_confidence")
  private Double ocrConfidence;

  @JsonProperty("extraction_confidence")
  private Double extractionConfidence;

  @JsonProperty("categorization_confidence")
  private Double categorizationConfidence;

  @JsonProperty("overall_confidence")
  private Double overallConfidence;

  /**
   * Calculates the average confidence score.
   * 
   * @return average of all confidence scores
   */
  public static ConfidenceScores calculate(double ocrConfidence,
      double extractionConfidence,
      double categorizationConfidence) {
    double overall = (ocrConfidence + extractionConfidence + categorizationConfidence) / 3.0;
    return ConfidenceScores.builder()
        .ocrConfidence(ocrConfidence)
        .extractionConfidence(extractionConfidence)
        .categorizationConfidence(categorizationConfidence)
        .overallConfidence(overall)
        .build();
  }
}
