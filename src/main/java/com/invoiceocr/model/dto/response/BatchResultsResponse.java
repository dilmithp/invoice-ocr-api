package com.invoiceocr.model.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.*;

import java.util.List;

/**
 * Response DTO for batch results retrieval.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class BatchResultsResponse {

  @JsonProperty("batch_id")
  private String batchId;

  private String status;

  private BatchSummary summary;

  private List<FileResult> results;

  private PaginationInfo pagination;
}
