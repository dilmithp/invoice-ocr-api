package com.invoiceocr.model.enums;

/**
 * Enumeration representing the processing status of invoice jobs.
 * 
 * <p>
 * Follows Single Responsibility Principle - only defines status states.
 * </p>
 */
public enum ProcessingStatus {

  /**
   * Job is queued and waiting to be processed.
   */
  QUEUED("queued"),

  /**
   * Job is currently being processed.
   */
  PROCESSING("processing"),

  /**
   * Job completed successfully.
   */
  COMPLETED("completed"),

  /**
   * Job failed during processing.
   */
  FAILED("failed"),

  /**
   * Batch job completed with some failures.
   */
  PARTIAL_SUCCESS("partial_success");

  private final String value;

  ProcessingStatus(String value) {
    this.value = value;
  }

  public String getValue() {
    return value;
  }

  /**
   * Converts a string value to ProcessingStatus enum.
   * 
   * @param value the string value to convert
   * @return the corresponding ProcessingStatus
   * @throws IllegalArgumentException if value is not valid
   */
  public static ProcessingStatus fromValue(String value) {
    for (ProcessingStatus status : ProcessingStatus.values()) {
      if (status.value.equalsIgnoreCase(value)) {
        return status;
      }
    }
    throw new IllegalArgumentException("Unknown processing status: " + value);
  }
}
