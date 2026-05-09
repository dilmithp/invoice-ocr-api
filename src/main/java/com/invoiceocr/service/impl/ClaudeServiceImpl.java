package com.invoiceocr.service.impl;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.invoiceocr.model.dto.response.*;
import com.invoiceocr.service.interfaces.DataOptimizer;
import com.invoiceocr.service.interfaces.OcrProcessor;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Primary;
import org.springframework.http.*;
import org.springframework.retry.annotation.Backoff;
import org.springframework.retry.annotation.Retryable;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.math.BigDecimal;
import java.util.*;

/**
 * Invoice data optimizer using Anthropic Claude.
 *
 * Uses tool use to guarantee structured JSON output and prompt caching
 * on the stable system prompt (saved per the 5-minute ephemeral TTL).
 */
@Service
@Primary
@RequiredArgsConstructor
@Slf4j
public class ClaudeServiceImpl implements DataOptimizer {

    private static final String ANTHROPIC_VERSION = "2023-06-01";
    private static final String TOOL_NAME = "extract_invoice_data";

    @Value("${anthropic.api-key}")
    private String apiKey;

    @Value("${anthropic.model:claude-opus-4-7}")
    private String model;

    @Value("${anthropic.base-url:https://api.anthropic.com/v1}")
    private String baseUrl;

    @Value("${anthropic.max-tokens:4096}")
    private int maxTokens;

    private final ObjectMapper objectMapper;
    private final RestTemplate restTemplate = new RestTemplate();

    @Override
    @Retryable(retryFor = {Exception.class}, maxAttempts = 3, backoff = @Backoff(delay = 2000, multiplier = 2))
    public InvoiceData optimizeAndCategorize(OcrProcessor.OcrResult ocrResult, ProcessingOptions options) {
        log.info("Processing invoice with Claude {}, extractLineItems={}, categorize={}",
                model, options.extractLineItems(), options.categorizeItems());
        try {
            Map<String, Object> requestBody = buildRequest(ocrResult, options);
            String responseJson = callClaude(requestBody);
            return parseToolUseResponse(responseJson);
        } catch (Exception e) {
            log.error("Claude processing failed: {}", e.getMessage(), e);
            throw new RuntimeException("Claude processing failed: " + e.getMessage(), e);
        }
    }

    // ─── Request assembly ────────────────────────────────────────────────────

    private Map<String, Object> buildRequest(OcrProcessor.OcrResult ocrResult, ProcessingOptions options)
            throws JsonProcessingException {

        Map<String, Object> request = new LinkedHashMap<>();
        request.put("model", model);
        request.put("max_tokens", maxTokens);

        // Stable system prompt with ephemeral cache_control.
        // cache_read_input_tokens will be non-zero on repeated calls within 5 minutes.
        Map<String, Object> systemBlock = new LinkedHashMap<>();
        systemBlock.put("type", "text");
        systemBlock.put("text", buildSystemPrompt(options));
        systemBlock.put("cache_control", Map.of("type", "ephemeral"));
        request.put("system", List.of(systemBlock));

        // Tool schema — forces a structured, validated JSON response.
        request.put("tools", List.of(buildTool(options.extractLineItems())));
        request.put("tool_choice", Map.of("type", "tool", "name", TOOL_NAME));

        request.put("messages", List.of(
                Map.of("role", "user", "content", buildUserMessage(ocrResult, options))
        ));

        return request;
    }

    // ─── System prompt (cached) ───────────────────────────────────────────────

    private String buildSystemPrompt(ProcessingOptions options) {
        StringBuilder p = new StringBuilder();
        p.append("""
You are a world-class invoice data extraction specialist. You process OCR output from \
Google Document AI and produce perfectly structured, validated invoice data.

## OCR Error Correction
Fix these automatically before extraction:
- Character confusion: 0↔O, 1↔I↔l, 5↔S, 8↔B, rn↔m, cl↔d
- Number formatting — determine decimal vs thousand separators from context:
  - European (comma-decimal): 1.234,56 → 1234.56
  - US/UK (period-decimal):   1,234.56 → 1234.56
  Clues: vendor country, currency symbol, value magnitude
- Rejoin values split across OCR lines
- Strip noise characters that don't belong in a field

## Date Normalization
Convert every date format to ISO 8601 (YYYY-MM-DD):
  01/15/2024 or Jan 15 2024          → 2024-01-15
  15/01/2024 or 15-Jan-2024           → 2024-01-15
  15.01.2024 or 15 janvier 2024       → 2024-01-15
Determine DD/MM vs MM/DD from context (vendor address, currency, language hint).

## Mathematical Validation
Cross-check amounts; prefer explicit stated values over calculated ones.
Tolerance: ±0.10 for rounding.
  line_total  = round(quantity × unit_price, 2)
  subtotal    ≈ Σ(line item totals)
  total       = subtotal + tax_amount

## Currency Detection
Output ISO 4217 3-letter codes: $ → USD/CAD/AUD, € → EUR, £ → GBP, ¥ → JPY/CNY, ₹ → INR.
Disambiguate using vendor country, billing address, or explicit currency label.
""");

        if (options.categorizeItems()) {
            p.append("""

## Expense Category Taxonomy — use ONLY these values:
Food & Groceries    → Fresh Food | Packaged Food | Beverages | Snacks
Cleaning Supplies   → Household Cleaning | Industrial Cleaning | Laundry
Office Supplies     → Stationery | Electronics | Furniture
Personal Care       → Hygiene Products | Cosmetics | Healthcare
Transportation      → Vehicle Expenses | Fuel | Public Transport
Utilities           → Electricity | Water | Internet | Phone
Dining & Entertainment → Restaurant | Recreation | Events
Professional Services  → Consulting | Legal | Accounting
Other               → Miscellaneous

Choose by matching item description + vendor type to the closest category.
""");
        }

        p.append("""

## Extraction Rules
- Extract ALL available data — do not leave fields null if the data exists anywhere
- Combine multi-line addresses into a single comma-separated string
- Preserve invoice number format exactly (including prefixes: INV-, #, etc.)
- Tax rates as decimals: 10% → 0.10, 20% → 0.20
- Correctly distinguish vendor (seller) from customer (buyer)
- Use null only when data is genuinely absent from the document
""");

        return p.toString();
    }

    // ─── Tool definition ─────────────────────────────────────────────────────

    private Map<String, Object> buildTool(boolean includeLineItems) {
        Map<String, Object> tool = new LinkedHashMap<>();
        tool.put("name", TOOL_NAME);
        tool.put("description",
                "Extract, OCR-correct, and mathematically validate all invoice data. " +
                "Always populate every field that can be inferred from the document.");
        tool.put("input_schema", buildToolSchema(includeLineItems));
        return tool;
    }

    private Map<String, Object> buildToolSchema(boolean includeLineItems) {
        // ── vendor ────────────────────────────────────────────────────────
        Map<String, Object> vendorProps = new LinkedHashMap<>();
        vendorProps.put("name",    field("Full legal vendor/supplier name"));
        vendorProps.put("address", field("Complete address — multi-line joined with commas"));
        vendorProps.put("tax_id",  field("VAT/Tax ID/EIN/ABN number"));
        vendorProps.put("email",   field("Vendor email address"));
        vendorProps.put("phone",   field("Vendor phone number"));

        // ── customer ──────────────────────────────────────────────────────
        Map<String, Object> customerProps = new LinkedHashMap<>();
        customerProps.put("name",    field("Full legal customer/buyer name"));
        customerProps.put("address", field("Customer billing address"));
        customerProps.put("contact", field("Customer contact person or reference"));

        // ── amounts ───────────────────────────────────────────────────────
        Map<String, Object> amountsProps = new LinkedHashMap<>();
        amountsProps.put("subtotal", numField("Pre-tax subtotal"));
        amountsProps.put("tax",      numField("Total tax/VAT amount"));
        amountsProps.put("total",    numField("Final total including all taxes"));
        amountsProps.put("currency", field("ISO 4217 currency code (USD, EUR, GBP, etc.)"));
        amountsProps.put("discount", numField("Discount amount if present"));

        // ── invoice_metadata ──────────────────────────────────────────────
        Map<String, Object> metaProps = new LinkedHashMap<>();
        metaProps.put("invoice_number", field("Invoice/bill number exactly as printed"));
        metaProps.put("invoice_date",   field("Invoice date — YYYY-MM-DD"));
        metaProps.put("due_date",       field("Payment due date — YYYY-MM-DD"));
        metaProps.put("payment_terms",  field("e.g. Net 30, Due on Receipt"));
        metaProps.put("po_number",      field("Purchase order number if referenced"));
        metaProps.put("vendor", objField("Seller information", vendorProps));
        metaProps.put("customer", objField("Buyer information", customerProps));
        metaProps.put("amounts", Map.of(
                "type", "object",
                "description", "Validated invoice totals",
                "properties", amountsProps,
                "required", List.of("total", "currency")));

        Map<String, Object> properties = new LinkedHashMap<>();
        properties.put("invoice_metadata", Map.of(
                "type", "object",
                "description", "Invoice header and financial summary",
                "properties", metaProps,
                "required", List.of("invoice_number", "invoice_date", "vendor", "amounts")));

        // ── line_items (optional) ─────────────────────────────────────────
        if (includeLineItems) {
            Map<String, Object> itemProps = new LinkedHashMap<>();
            itemProps.put("line_number",     intField("Sequential line number starting from 1"));
            itemProps.put("description",     field("Full item or service description"));
            itemProps.put("quantity",        numField("Quantity ordered or billed"));
            itemProps.put("unit_price",      numField("Price per single unit"));
            itemProps.put("total",           numField("Line total (quantity × unit_price)"));
            itemProps.put("category",        field("Expense category from taxonomy"));
            itemProps.put("subcategory",     field("Expense subcategory from taxonomy"));
            itemProps.put("tax_rate",        numField("Tax rate as decimal, e.g. 0.10 for 10%"));
            itemProps.put("product_code",    field("Product SKU or item code"));
            itemProps.put("unit_of_measure", field("Unit: each, hour, kg, liter, etc."));

            properties.put("line_items", Map.of(
                    "type", "array",
                    "description", "All individual line items on the invoice",
                    "items", Map.of(
                            "type", "object",
                            "properties", itemProps,
                            "required", List.of("description", "total"))));
        }

        Map<String, Object> schema = new LinkedHashMap<>();
        schema.put("type", "object");
        schema.put("properties", properties);
        schema.put("required", List.of("invoice_metadata"));
        return schema;
    }

    // ─── User message ─────────────────────────────────────────────────────────

    private String buildUserMessage(OcrProcessor.OcrResult ocrResult, ProcessingOptions options)
            throws JsonProcessingException {
        StringBuilder msg = new StringBuilder();
        msg.append("Extract all invoice data from the OCR output below.\n");
        msg.append("Language hint: ").append(options.language() != null ? options.language() : "en").append("\n");
        if (options.categorizeItems()) {
            msg.append("Categorize every line item using the taxonomy.\n");
        }

        msg.append("\n### Structured OCR Entities (Google Document AI)\n");
        if (ocrResult.extractedData() != null && !ocrResult.extractedData().isEmpty()) {
            msg.append(objectMapper.writeValueAsString(ocrResult.extractedData()));
        } else {
            msg.append("(no structured entities)");
        }

        if (ocrResult.rawText() != null && !ocrResult.rawText().isBlank()) {
            msg.append("\n\n### Raw OCR Text\n");
            msg.append(truncate(ocrResult.rawText(), 3500));
        }

        msg.append(String.format("%n%nOCR confidence: %.2f", ocrResult.confidence()));
        return msg.toString();
    }

    // ─── HTTP call ────────────────────────────────────────────────────────────

    @SuppressWarnings("unchecked")
    private String callClaude(Map<String, Object> requestBody) throws JsonProcessingException {
        String url = baseUrl + "/messages";

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("x-api-key", apiKey);
        headers.set("anthropic-version", ANTHROPIC_VERSION);
        // Required for cache_control on system blocks
        headers.set("anthropic-beta", "prompt-caching-2024-07-31");

        String body = objectMapper.writeValueAsString(requestBody);
        ResponseEntity<String> response = restTemplate.exchange(
                url, HttpMethod.POST, new HttpEntity<>(body, headers), String.class);

        if (!response.getStatusCode().is2xxSuccessful() || response.getBody() == null) {
            throw new RuntimeException("Claude API error: " + response.getStatusCode());
        }

        try {
            Map<String, Object> resp = objectMapper.readValue(response.getBody(), Map.class);
            Map<String, Object> usage = (Map<String, Object>) resp.get("usage");
            if (usage != null) {
                log.info("Claude token usage — input: {}, output: {}, cache_read: {}, cache_write: {}",
                        usage.get("input_tokens"), usage.get("output_tokens"),
                        usage.get("cache_read_input_tokens"), usage.get("cache_creation_input_tokens"));
            }
        } catch (Exception ignored) {}

        return response.getBody();
    }

    // ─── Response parsing ─────────────────────────────────────────────────────

    @SuppressWarnings("unchecked")
    private InvoiceData parseToolUseResponse(String responseJson) throws JsonProcessingException {
        Map<String, Object> response = objectMapper.readValue(responseJson, Map.class);
        List<Map<String, Object>> content = (List<Map<String, Object>>) response.get("content");

        if (content == null || content.isEmpty()) {
            throw new RuntimeException("Empty content in Claude response");
        }

        for (Map<String, Object> block : content) {
            if ("tool_use".equals(block.get("type")) && TOOL_NAME.equals(block.get("name"))) {
                Map<String, Object> input = (Map<String, Object>) block.get("input");
                if (input == null) throw new RuntimeException("Null tool_use input from Claude");
                return parseInput(input);
            }
        }

        throw new RuntimeException("No " + TOOL_NAME + " block in Claude response");
    }

    @SuppressWarnings("unchecked")
    private InvoiceData parseInput(Map<String, Object> input) {
        InvoiceData.InvoiceDataBuilder builder = InvoiceData.builder();

        if (input.get("invoice_metadata") instanceof Map) {
            builder.invoiceMetadata(parseMetadata((Map<String, Object>) input.get("invoice_metadata")));
        }
        if (input.get("line_items") instanceof List) {
            builder.lineItems(parseLineItems((List<Map<String, Object>>) input.get("line_items")));
        }

        return builder.build();
    }

    @SuppressWarnings("unchecked")
    private InvoiceMetadata parseMetadata(Map<String, Object> meta) {
        InvoiceMetadata.InvoiceMetadataBuilder b = InvoiceMetadata.builder();
        b.invoiceNumber((String) meta.get("invoice_number"));
        b.invoiceDate((String) meta.get("invoice_date"));
        b.dueDate((String) meta.get("due_date"));
        b.paymentTerms((String) meta.get("payment_terms"));

        if (meta.get("vendor") instanceof Map) {
            Map<String, Object> v = (Map<String, Object>) meta.get("vendor");
            b.vendor(VendorInfo.builder()
                    .name((String) v.get("name"))
                    .address((String) v.get("address"))
                    .taxId((String) v.get("tax_id"))
                    .email((String) v.get("email"))
                    .phone((String) v.get("phone"))
                    .build());
        }

        if (meta.get("customer") instanceof Map) {
            Map<String, Object> c = (Map<String, Object>) meta.get("customer");
            b.customer(CustomerInfo.builder()
                    .name((String) c.get("name"))
                    .address((String) c.get("address"))
                    .contact((String) c.get("contact"))
                    .build());
        }

        if (meta.get("amounts") instanceof Map) {
            Map<String, Object> a = (Map<String, Object>) meta.get("amounts");
            b.amounts(AmountsInfo.builder()
                    .subtotal(toBigDecimal(a.get("subtotal")))
                    .tax(toBigDecimal(a.get("tax")))
                    .total(toBigDecimal(a.get("total")))
                    .currency((String) a.get("currency"))
                    .build());
        }

        return b.build();
    }

    private List<LineItemData> parseLineItems(List<Map<String, Object>> items) {
        if (items == null) return List.of();
        List<LineItemData> result = new ArrayList<>(items.size());
        for (Map<String, Object> item : items) {
            result.add(LineItemData.builder()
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
        return result;
    }

    // ─── Schema helpers ───────────────────────────────────────────────────────

    private Map<String, Object> field(String description) {
        return Map.of("type", "string", "description", description);
    }

    private Map<String, Object> numField(String description) {
        return Map.of("type", "number", "description", description);
    }

    private Map<String, Object> intField(String description) {
        return Map.of("type", "integer", "description", description);
    }

    private Map<String, Object> objField(String description, Map<String, Object> properties) {
        return Map.of("type", "object", "description", description, "properties", properties);
    }

    // ─── Type conversion ─────────────────────────────────────────────────────

    private BigDecimal toBigDecimal(Object value) {
        if (value == null) return null;
        if (value instanceof Number) return BigDecimal.valueOf(((Number) value).doubleValue());
        try { return new BigDecimal(value.toString()); }
        catch (NumberFormatException e) { return null; }
    }

    private Integer toInteger(Object value) {
        if (value == null) return null;
        if (value instanceof Number) return ((Number) value).intValue();
        try { return Integer.parseInt(value.toString()); }
        catch (NumberFormatException e) { return null; }
    }

    private String truncate(String text, int max) {
        if (text == null || text.length() <= max) return text;
        return text.substring(0, max) + "...";
    }
}
