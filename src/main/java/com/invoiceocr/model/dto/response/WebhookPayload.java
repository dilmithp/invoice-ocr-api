package com.invoiceocr.model.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.*;

import java.time.LocalDateTime;

/**
 * DTO for webhook payload sent to clients.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class WebhookPayload {

  @JsonProperty("batch_id")
  private String batchId;

  private String status;

  private WebhookSummary summary;

  @JsonProperty("results_url")
  private String resultsUrl;

  @JsonProperty("completed_at")
  private LocalDateTime completedAt;

  /**
   * DTO for webhook summary.
   */
  @Getter
  @Setter
  @NoArgsConstructor
  @AllArgsConstructor
  @Builder
  public static class WebhookSummary {
    private Integer total;
    private Integer successful;
    private Integer failed;

    @JsonProperty("processing_time_seconds")
    private Long processingTimeSeconds;
  }
}
