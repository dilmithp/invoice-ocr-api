package com.invoiceocr.model.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.*;

import java.time.LocalDateTime;

/**
 * Response DTO for batch job creation.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class BatchCreateResponse {

  @JsonProperty("batch_id")
  private String batchId;

  private String status;

  @JsonProperty("total_files")
  private Integer totalFiles;

  @JsonProperty("estimated_completion_time")
  private LocalDateTime estimatedCompletionTime;

  @JsonProperty("status_url")
  private String statusUrl;

  @JsonProperty("created_at")
  private LocalDateTime createdAt;

  /**
   * Creates a queued batch response.
   */
  public static BatchCreateResponse queued(String batchId, int totalFiles,
      LocalDateTime estimatedCompletion) {
    return BatchCreateResponse.builder()
        .batchId(batchId)
        .status("queued")
        .totalFiles(totalFiles)
        .estimatedCompletionTime(estimatedCompletion)
        .statusUrl("/api/v1/invoice/batch/" + batchId)
        .createdAt(LocalDateTime.now())
        .build();
  }
}
