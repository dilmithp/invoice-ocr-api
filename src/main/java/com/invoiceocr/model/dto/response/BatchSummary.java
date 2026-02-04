package com.invoiceocr.model.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.*;

/**
 * DTO for batch summary statistics.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class BatchSummary {

  private Integer total;

  private Integer successful;

  private Integer failed;

  @Builder.Default
  private Long totalProcessingTimeMs = 0L;
}
