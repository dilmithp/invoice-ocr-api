package com.invoiceocr.model.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.*;

import java.time.LocalDateTime;

/**
 * Response DTO for batch job status.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class BatchStatusResponse {

  @JsonProperty("batch_id")
  private String batchId;

  private String status;

  @JsonProperty("total_files")
  private Integer totalFiles;

  private Integer completed;

  private Integer processing;

  private Integer failed;

  private Integer queued;

  @JsonProperty("progress_percentage")
  private Integer progressPercentage;

  @JsonProperty("started_at")
  private LocalDateTime startedAt;

  @JsonProperty("estimated_completion")
  private LocalDateTime estimatedCompletion;

  @JsonProperty("completed_at")
  private LocalDateTime completedAt;
}
