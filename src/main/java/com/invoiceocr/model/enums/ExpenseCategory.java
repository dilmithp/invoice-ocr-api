package com.invoiceocr.model.enums;

/**
 * Enumeration representing expense categories for invoice line items.
 * 
 * <p>
 * Follows Single Responsibility Principle - only defines expense categories.
 * </p>
 */
public enum ExpenseCategory {

  FOOD_AND_GROCERIES("Food & Groceries", new String[] {
      "Fresh Food", "Packaged Food", "Beverages", "Snacks"
  }),

  CLEANING_SUPPLIES("Cleaning Supplies", new String[] {
      "Household Cleaning", "Industrial Cleaning", "Laundry"
  }),

  OFFICE_SUPPLIES("Office Supplies", new String[] {
      "Stationery", "Electronics", "Furniture"
  }),

  PERSONAL_CARE("Personal Care", new String[] {
      "Hygiene Products", "Cosmetics", "Healthcare"
  }),

  TRANSPORTATION("Transportation", new String[] {
      "Vehicle Expenses", "Fuel", "Public Transport"
  }),

  UTILITIES("Utilities", new String[] {
      "Electricity", "Water", "Internet", "Phone"
  }),

  DINING_AND_ENTERTAINMENT("Dining & Entertainment", new String[] {
      "Restaurant", "Recreation", "Events"
  }),

  PROFESSIONAL_SERVICES("Professional Services", new String[] {
      "Consulting", "Legal", "Accounting"
  }),

  OTHER("Other", new String[] {
      "Miscellaneous"
  });

  private final String displayName;
  private final String[] subcategories;

  ExpenseCategory(String displayName, String[] subcategories) {
    this.displayName = displayName;
    this.subcategories = subcategories;
  }

  public String getDisplayName() {
    return displayName;
  }

  public String[] getSubcategories() {
    return subcategories;
  }

  /**
   * Checks if the given subcategory is valid for this category.
   * 
   * @param subcategory the subcategory to check
   * @return true if valid, false otherwise
   */
  public boolean isValidSubcategory(String subcategory) {
    for (String sub : subcategories) {
      if (sub.equalsIgnoreCase(subcategory)) {
        return true;
      }
    }
    return false;
  }

  /**
   * Finds ExpenseCategory by display name.
   * 
   * @param displayName the display name to search for
   * @return the matching ExpenseCategory or OTHER if not found
   */
  public static ExpenseCategory fromDisplayName(String displayName) {
    for (ExpenseCategory category : ExpenseCategory.values()) {
      if (category.displayName.equalsIgnoreCase(displayName)) {
        return category;
      }
    }
    return OTHER;
  }
}
