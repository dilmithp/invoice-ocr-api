package com.invoiceocr.model.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.*;

/**
 * Response DTO for single invoice processing.
 * 
 * <p>
 * Follows Single Responsibility Principle - carries response data only.
 * </p>
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class InvoiceProcessResponse {

  @JsonProperty("job_id")
  private String jobId;

  private String status;

  @JsonProperty("processing_time_ms")
  private Long processingTimeMs;

  @JsonProperty("file_hash")
  private String fileHash;

  private InvoiceData data;

  /**
   * Creates a successful response.
   */
  public static InvoiceProcessResponse success(String jobId, InvoiceData data,
      long processingTimeMs, String fileHash) {
    return InvoiceProcessResponse.builder()
        .jobId(jobId)
        .status("completed")
        .processingTimeMs(processingTimeMs)
        .fileHash(fileHash)
        .data(data)
        .build();
  }

  /**
   * Creates a cached response.
   */
  public static InvoiceProcessResponse cached(String jobId, InvoiceData data,
      long processingTimeMs, String fileHash) {
    return InvoiceProcessResponse.builder()
        .jobId(jobId)
        .status("completed_cached")
        .processingTimeMs(processingTimeMs)
        .fileHash(fileHash)
        .data(data)
        .build();
  }
}
