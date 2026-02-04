package com.invoiceocr.model.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.*;

/**
 * DTO for pagination information.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class PaginationInfo {

  @JsonProperty("current_page")
  private Integer currentPage;

  @JsonProperty("total_pages")
  private Integer totalPages;

  @JsonProperty("per_page")
  private Integer perPage;

  @JsonProperty("total_results")
  private Integer totalResults;

  /**
   * Creates pagination info.
   */
  public static PaginationInfo of(int currentPage, int perPage, int totalResults) {
    int totalPages = (int) Math.ceil((double) totalResults / perPage);
    return PaginationInfo.builder()
        .currentPage(currentPage)
        .perPage(perPage)
        .totalResults(totalResults)
        .totalPages(totalPages)
        .build();
  }
}
