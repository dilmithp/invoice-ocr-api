package com.invoiceocr.service.impl;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.invoiceocr.model.dto.response.*;
import com.invoiceocr.service.interfaces.DataOptimizer;
import com.invoiceocr.service.interfaces.OcrProcessor;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.retry.annotation.Backoff;
import org.springframework.retry.annotation.Retryable;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.math.BigDecimal;
import java.util.*;

/**
 * Implementation of DataOptimizer using OpenAI GPT-4o.
 * 
 * <p>
 * Follows Single Responsibility Principle - only handles OpenAI API operations.
 * </p>
 * <p>
 * Follows Liskov Substitution Principle - fully substitutable for DataOptimizer
 * interface.
 * </p>
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class OpenAIServiceImpl implements DataOptimizer {

  @Value("${openai.api-key}")
  private String apiKey;

  @Value("${openai.model:gpt-4o}")
  private String model;

  @Value("${openai.base-url:https://api.openai.com/v1}")
  private String baseUrl;

  @Value("${openai.temperature:0.2}")
  private double temperature;

  private final ObjectMapper objectMapper;
  private final RestTemplate restTemplate = new RestTemplate();

  @Override
  @Retryable(retryFor = { Exception.class }, maxAttempts = 3, backoff = @Backoff(delay = 2000, multiplier = 2))
  public InvoiceData optimizeAndCategorize(OcrProcessor.OcrResult ocrResult, ProcessingOptions options) {
    log.info("Optimizing data with OpenAI GPT-4o, extractLineItems: {}, categorize: {}",
        options.extractLineItems(), options.categorizeItems());

    try {
      String prompt = buildPrompt(ocrResult, options);
      String jsonResponse = callOpenAI(prompt);
      return parseResponse(jsonResponse);

    } catch (Exception e) {
      log.error("Error processing with OpenAI: {}", e.getMessage(), e);
      throw new RuntimeException("OpenAI processing failed: " + e.getMessage(), e);
    }
  }

  /**
   * Builds the prompt for OpenAI GPT-4o.
   */
  private String buildPrompt(OcrProcessor.OcrResult ocrResult, ProcessingOptions options) {
    StringBuilder prompt = new StringBuilder();

    prompt.append("You are an expert invoice data processor. Your task is to:\n");
    prompt.append("1. Validate and clean the OCR-extracted invoice data\n");
    prompt.append("2. Correct any obvious OCR errors\n");
    prompt.append("3. Structure the data in the specified JSON format\n");

    if (options.categorizeItems()) {
      prompt.append("4. Categorize each line item into appropriate expense categories\n\n");
      prompt.append(getExpenseCategories());
    }

    prompt.append("\nRaw OCR Data:\n");
    try {
      prompt.append(objectMapper.writeValueAsString(ocrResult.extractedData()));
    } catch (JsonProcessingException e) {
      prompt.append(ocrResult.extractedData().toString());
    }

    if (ocrResult.rawText() != null && !ocrResult.rawText().isEmpty()) {
      prompt.append("\n\nRaw OCR Text:\n");
      prompt.append(truncateText(ocrResult.rawText(), 2000));
    }

    prompt.append("\n\nReturn ONLY valid JSON in this exact format:\n");
    prompt.append(getExpectedJsonSchema(options.extractLineItems()));

    return prompt.toString();
  }

  /**
   * Calls the OpenAI API.
   */
  @SuppressWarnings("unchecked")
  private String callOpenAI(String prompt) {
    String url = baseUrl + "/chat/completions";

    HttpHeaders headers = new HttpHeaders();
    headers.setContentType(MediaType.APPLICATION_JSON);
    headers.setBearerAuth(apiKey);

    Map<String, Object> message = new HashMap<>();
    message.put("role", "user");
    message.put("content", prompt);

    Map<String, Object> requestBody = new HashMap<>();
    requestBody.put("model", model);
    requestBody.put("messages", List.of(message));
    requestBody.put("response_format", Map.of("type", "json_object"));
    requestBody.put("temperature", temperature);
    requestBody.put("max_tokens", 4096);

    HttpEntity<Map<String, Object>> request = new HttpEntity<>(requestBody, headers);

    log.debug("Sending request to OpenAI API");
    ResponseEntity<Map> response = restTemplate.exchange(url, HttpMethod.POST, request, Map.class);

    Map<String, Object> responseBody = response.getBody();
    if (responseBody == null) {
      throw new RuntimeException("Empty response from OpenAI API");
    }

    List<Map<String, Object>> choices = (List<Map<String, Object>>) responseBody.get("choices");
    if (choices == null || choices.isEmpty()) {
      throw new RuntimeException("No choices in OpenAI response");
    }

    Map<String, Object> firstChoice = choices.get(0);
    Map<String, Object> messageContent = (Map<String, Object>) firstChoice.get("message");

    log.debug("Received response from OpenAI API");
    return (String) messageContent.get("content");
  }

  /**
   * Parses the JSON response from OpenAI into InvoiceData.
   */
  @SuppressWarnings("unchecked")
  private InvoiceData parseResponse(String jsonResponse) throws JsonProcessingException {
    Map<String, Object> data = objectMapper.readValue(jsonResponse, Map.class);

    InvoiceData.InvoiceDataBuilder builder = InvoiceData.builder();

    // Parse invoice metadata
    if (data.containsKey("invoice_metadata")) {
      Map<String, Object> metadata = (Map<String, Object>) data.get("invoice_metadata");
      builder.invoiceMetadata(parseMetadata(metadata));
    }

    // Parse line items
    if (data.containsKey("line_items")) {
      List<Map<String, Object>> items = (List<Map<String, Object>>) data.get("line_items");
      builder.lineItems(parseLineItems(items));
    }

    return builder.build();
  }

  /**
   * Parses invoice metadata from the response.
   */
  @SuppressWarnings("unchecked")
  private InvoiceMetadata parseMetadata(Map<String, Object> metadata) {
    InvoiceMetadata.InvoiceMetadataBuilder builder = InvoiceMetadata.builder();

    builder.invoiceNumber((String) metadata.get("invoice_number"));
    builder.invoiceDate((String) metadata.get("invoice_date"));
    builder.dueDate((String) metadata.get("due_date"));
    builder.paymentTerms((String) metadata.get("payment_terms"));

    if (metadata.containsKey("vendor")) {
      Map<String, Object> vendor = (Map<String, Object>) metadata.get("vendor");
      builder.vendor(VendorInfo.builder()
          .name((String) vendor.get("name"))
          .address((String) vendor.get("address"))
          .taxId((String) vendor.get("tax_id"))
          .email((String) vendor.get("email"))
          .phone((String) vendor.get("phone"))
          .build());
    }

    if (metadata.containsKey("customer")) {
      Map<String, Object> customer = (Map<String, Object>) metadata.get("customer");
      builder.customer(CustomerInfo.builder()
          .name((String) customer.get("name"))
          .address((String) customer.get("address"))
          .contact((String) customer.get("contact"))
          .build());
    }

    if (metadata.containsKey("amounts")) {
      Map<String, Object> amounts = (Map<String, Object>) metadata.get("amounts");
      builder.amounts(AmountsInfo.builder()
          .subtotal(toBigDecimal(amounts.get("subtotal")))
          .tax(toBigDecimal(amounts.get("tax")))
          .total(toBigDecimal(amounts.get("total")))
          .currency((String) amounts.get("currency"))
          .build());
    }

    return builder.build();
  }

  /**
   * Parses line items from the response.
   */
  private List<LineItemData> parseLineItems(List<Map<String, Object>> items) {
    List<LineItemData> lineItems = new ArrayList<>();

    for (Map<String, Object> item : items) {
      lineItems.add(LineItemData.builder()
          .lineNumber(toInteger(item.get("line_number")))
          .description((String) item.get("description"))
          .quantity(toBigDecimal(item.get("quantity")))
          .unitPrice(toBigDecimal(item.get("unit_price")))
          .total(toBigDecimal(item.get("total")))
          .category((String) item.get("category"))
          .subcategory((String) item.get("subcategory"))
          .taxRate(toBigDecimal(item.get("tax_rate")))
          .productCode((String) item.get("product_code"))
          .unitOfMeasure((String) item.get("unit_of_measure"))
          .build());
    }

    return lineItems;
  }

  /**
   * Converts object to BigDecimal safely.
   */
  private BigDecimal toBigDecimal(Object value) {
    if (value == null)
      return null;
    if (value instanceof Number) {
      return BigDecimal.valueOf(((Number) value).doubleValue());
    }
    try {
      return new BigDecimal(value.toString());
    } catch (NumberFormatException e) {
      return null;
    }
  }

  /**
   * Converts object to Integer safely.
   */
  private Integer toInteger(Object value) {
    if (value == null)
      return null;
    if (value instanceof Number) {
      return ((Number) value).intValue();
    }
    try {
      return Integer.parseInt(value.toString());
    } catch (NumberFormatException e) {
      return null;
    }
  }

  /**
   * Truncates text to a maximum length.
   */
  private String truncateText(String text, int maxLength) {
    if (text == null || text.length() <= maxLength)
      return text;
    return text.substring(0, maxLength) + "...";
  }

  /**
   * Returns the expense categories for the prompt.
   */
  private String getExpenseCategories() {
    return """
        Expense Categories:
        - Food & Groceries (subcategories: Fresh Food, Packaged Food, Beverages, Snacks)
        - Cleaning Supplies (subcategories: Household Cleaning, Industrial Cleaning, Laundry)
        - Office Supplies (subcategories: Stationery, Electronics, Furniture)
        - Personal Care (subcategories: Hygiene Products, Cosmetics, Healthcare)
        - Transportation (subcategories: Vehicle Expenses, Fuel, Public Transport)
        - Utilities (subcategories: Electricity, Water, Internet, Phone)
        - Dining & Entertainment (subcategories: Restaurant, Recreation, Events)
        - Professional Services (subcategories: Consulting, Legal, Accounting)
        - Other (subcategories: Miscellaneous)
        """;
  }

  /**
   * Returns the expected JSON schema for the prompt.
   */
  private String getExpectedJsonSchema(boolean includeLineItems) {
    if (includeLineItems) {
      return """
          {
            "invoice_metadata": {
              "invoice_number": "string",
              "invoice_date": "YYYY-MM-DD",
              "due_date": "YYYY-MM-DD or null",
              "vendor": {
                "name": "string",
                "address": "string or null",
                "tax_id": "string or null",
                "email": "string or null",
                "phone": "string or null"
              },
              "customer": {
                "name": "string or null",
                "address": "string or null",
                "contact": "string or null"
              },
              "amounts": {
                "subtotal": number,
                "tax": number,
                "total": number,
                "currency": "string (3-letter code)"
              },
              "payment_terms": "string or null"
            },
            "line_items": [
              {
                "line_number": number,
                "description": "string",
                "quantity": number,
                "unit_price": number,
                "total": number,
                "category": "string",
                "subcategory": "string",
                "tax_rate": number or null
              }
            ]
          }
          """;
    } else {
      return """
          {
            "invoice_metadata": {
              "invoice_number": "string",
              "invoice_date": "YYYY-MM-DD",
              "due_date": "YYYY-MM-DD or null",
              "vendor": {
                "name": "string",
                "address": "string or null",
                "tax_id": "string or null",
                "email": "string or null",
                "phone": "string or null"
              },
              "customer": {
                "name": "string or null",
                "address": "string or null",
                "contact": "string or null"
              },
              "amounts": {
                "subtotal": number,
                "tax": number,
                "total": number,
                "currency": "string (3-letter code)"
              },
              "payment_terms": "string or null"
            }
          }
          """;
    }
  }
}
