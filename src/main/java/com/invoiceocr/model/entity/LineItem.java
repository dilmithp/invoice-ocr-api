package com.invoiceocr.model.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Entity representing a line item within an invoice.
 * 
 * <p>
 * Follows Single Responsibility Principle - manages line item data only.
 * </p>
 */
@Entity
@Table(name = "line_items", indexes = {
    @Index(name = "idx_line_items_invoice_id", columnList = "invoice_id"),
    @Index(name = "idx_line_items_category", columnList = "category")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LineItem {

  @Id
  @GeneratedValue(strategy = GenerationType.UUID)
  private UUID id;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "invoice_id", nullable = false)
  private ProcessedInvoice processedInvoice;

  @Column(name = "line_number")
  private Integer lineNumber;

  @Column(name = "description", length = 2000)
  private String description;

  @Column(name = "quantity", precision = 10, scale = 2)
  private BigDecimal quantity;

  @Column(name = "unit_price", precision = 15, scale = 2)
  private BigDecimal unitPrice;

  @Column(name = "total", precision = 15, scale = 2)
  private BigDecimal total;

  @Column(name = "category")
  private String category;

  @Column(name = "subcategory")
  private String subcategory;

  @Column(name = "tax_rate", precision = 10, scale = 4)
  private BigDecimal taxRate;

  @Column(name = "product_code")
  private String productCode;

  @Column(name = "unit_of_measure")
  private String unitOfMeasure;

  /**
   * Calculates the total if not provided.
   * 
   * @return calculated total or existing total
   */
  public BigDecimal getCalculatedTotal() {
    if (total != null) {
      return total;
    }
    if (quantity != null && unitPrice != null) {
      return quantity.multiply(unitPrice);
    }
    return BigDecimal.ZERO;
  }

  /**
   * Calculates tax amount based on tax rate and total.
   * 
   * @return tax amount or zero if no tax rate
   */
  public BigDecimal getTaxAmount() {
    if (taxRate == null || total == null) {
      return BigDecimal.ZERO;
    }
    return total.multiply(taxRate);
  }
}
