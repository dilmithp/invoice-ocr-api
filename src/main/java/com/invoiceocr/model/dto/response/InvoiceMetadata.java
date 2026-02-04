package com.invoiceocr.model.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.*;

/**
 * DTO representing invoice metadata.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class InvoiceMetadata {

  @JsonProperty("invoice_number")
  private String invoiceNumber;

  @JsonProperty("invoice_date")
  private String invoiceDate;

  @JsonProperty("due_date")
  private String dueDate;

  private VendorInfo vendor;

  private CustomerInfo customer;

  private AmountsInfo amounts;

  @JsonProperty("payment_terms")
  private String paymentTerms;
}
