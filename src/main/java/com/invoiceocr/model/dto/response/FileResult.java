package com.invoiceocr.model.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.*;

/**
 * DTO for individual file result in batch.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class FileResult {

  @JsonProperty("file_id")
  private String fileId;

  @JsonProperty("file_name")
  private String fileName;

  private String status;

  @JsonProperty("processing_time_ms")
  private Long processingTimeMs;

  private InvoiceData data;

  private ErrorInfo error;
}
