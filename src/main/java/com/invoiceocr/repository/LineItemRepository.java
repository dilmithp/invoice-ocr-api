package com.invoiceocr.repository;

import com.invoiceocr.model.entity.LineItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/**
 * Repository for LineItem entity operations.
 * 
 * <p>
 * Follows Single Responsibility Principle - only handles LineItem persistence.
 * </p>
 */
@Repository
public interface LineItemRepository extends JpaRepository<LineItem, UUID> {

  List<LineItem> findByProcessedInvoiceId(UUID processedInvoiceId);

  List<LineItem> findByCategory(String category);

  List<LineItem> findByCategoryAndSubcategory(String category, String subcategory);

  @Query("SELECT l FROM LineItem l WHERE l.processedInvoice.id = :invoiceId ORDER BY l.lineNumber")
  List<LineItem> findByInvoiceIdOrdered(@Param("invoiceId") UUID invoiceId);

  @Query("SELECT SUM(l.total) FROM LineItem l WHERE l.category = :category")
  BigDecimal sumTotalByCategory(@Param("category") String category);

  @Query("SELECT DISTINCT l.category FROM LineItem l")
  List<String> findAllCategories();

  @Query("SELECT DISTINCT l.subcategory FROM LineItem l WHERE l.category = :category")
  List<String> findSubcategoriesByCategory(@Param("category") String category);
}
