package com.invoiceocr.model.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Entity representing a processed invoice with extracted data.
 * 
 * <p>
 * Follows Single Responsibility Principle - manages processed invoice data
 * only.
 * </p>
 */
@Entity
@Table(name = "processed_invoices", indexes = {
    @Index(name = "idx_processed_invoices_invoice_number", columnList = "invoiceNumber"),
    @Index(name = "idx_processed_invoices_vendor_name", columnList = "vendorName"),
    @Index(name = "idx_processed_invoices_invoice_date", columnList = "invoiceDate"),
    @Index(name = "idx_processed_invoices_confidence", columnList = "overallConfidence")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ProcessedInvoice {

  @Id
  @GeneratedValue(strategy = GenerationType.UUID)
  private UUID id;

  @OneToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "file_id", nullable = false)
  private InvoiceFile invoiceFile;

  @Column(name = "invoice_number")
  private String invoiceNumber;

  @Column(name = "invoice_date")
  private LocalDate invoiceDate;

  @Column(name = "due_date")
  private LocalDate dueDate;

  @Column(name = "vendor_name", length = 500)
  private String vendorName;

  @Column(name = "vendor_address", length = 1000)
  private String vendorAddress;

  @Column(name = "vendor_tax_id")
  private String vendorTaxId;

  @Column(name = "vendor_email")
  private String vendorEmail;

  @Column(name = "vendor_phone")
  private String vendorPhone;

  @Column(name = "customer_name", length = 500)
  private String customerName;

  @Column(name = "customer_address", length = 1000)
  private String customerAddress;

  @Column(name = "customer_contact")
  private String customerContact;

  @Column(name = "subtotal", precision = 15, scale = 2)
  private BigDecimal subtotal;

  @Column(name = "tax_amount", precision = 15, scale = 2)
  private BigDecimal taxAmount;

  @Column(name = "total_amount", precision = 15, scale = 2)
  private BigDecimal totalAmount;

  @Column(name = "currency", length = 3)
  private String currency;

  @Column(name = "payment_terms")
  private String paymentTerms;

  @Column(name = "ocr_confidence", precision = 3, scale = 2)
  private BigDecimal ocrConfidence;

  @Column(name = "extraction_confidence", precision = 3, scale = 2)
  private BigDecimal extractionConfidence;

  @Column(name = "categorization_confidence", precision = 3, scale = 2)
  private BigDecimal categorizationConfidence;

  @Column(name = "overall_confidence", precision = 3, scale = 2)
  private BigDecimal overallConfidence;

  @Column(name = "requires_review")
  @Builder.Default
  private Boolean requiresReview = false;

  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "invoice_data", columnDefinition = "jsonb")
  private Map<String, Object> invoiceData;

  @CreationTimestamp
  @Column(name = "created_at", nullable = false, updatable = false)
  private LocalDateTime createdAt;

  @OneToMany(mappedBy = "processedInvoice", cascade = CascadeType.ALL, orphanRemoval = true)
  @Builder.Default
  private List<LineItem> lineItems = new ArrayList<>();

  /**
   * Adds a line item to this invoice.
   * 
   * @param lineItem the line item to add
   */
  public void addLineItem(LineItem lineItem) {
    lineItems.add(lineItem);
    lineItem.setProcessedInvoice(this);
  }

  /**
   * Removes a line item from this invoice.
   * 
   * @param lineItem the line item to remove
   */
  public void removeLineItem(LineItem lineItem) {
    lineItems.remove(lineItem);
    lineItem.setProcessedInvoice(null);
  }

  /**
   * Checks if the invoice requires manual review based on confidence scores.
   * 
   * @return true if overall confidence is below 85%
   */
  public boolean needsReview() {
    return overallConfidence != null &&
        overallConfidence.compareTo(BigDecimal.valueOf(0.85)) < 0;
  }
}
