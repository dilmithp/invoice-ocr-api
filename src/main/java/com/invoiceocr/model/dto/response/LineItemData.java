package com.invoiceocr.model.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.*;

import java.math.BigDecimal;

/**
 * DTO representing a line item in an invoice.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class LineItemData {

  @JsonProperty("line_number")
  private Integer lineNumber;

  private String description;

  private BigDecimal quantity;

  @JsonProperty("unit_price")
  private BigDecimal unitPrice;

  private BigDecimal total;

  private String category;

  private String subcategory;

  @JsonProperty("tax_rate")
  private BigDecimal taxRate;

  @JsonProperty("product_code")
  private String productCode;

  @JsonProperty("unit_of_measure")
  private String unitOfMeasure;
}
