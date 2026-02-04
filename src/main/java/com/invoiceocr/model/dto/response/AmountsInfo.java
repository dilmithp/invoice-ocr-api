package com.invoiceocr.model.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.*;

import java.math.BigDecimal;

/**
 * DTO representing invoice amounts.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class AmountsInfo {

  private BigDecimal subtotal;

  private BigDecimal tax;

  private BigDecimal total;

  private String currency;
}
