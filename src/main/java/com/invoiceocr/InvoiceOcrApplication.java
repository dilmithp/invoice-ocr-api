package com.invoiceocr;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.retry.annotation.EnableRetry;

/**
 * Main application class for Invoice OCR Processing API.
 * 
 * <p>
 * This application provides REST endpoints for processing invoices using
 * Google Document AI for OCR and OpenAI GPT-4o for data optimization and
 * categorization.
 * </p>
 * 
 * <p>
 * Key features:
 * </p>
 * <ul>
 * <li>Single invoice synchronous processing</li>
 * <li>Batch invoice asynchronous processing with webhook callbacks</li>
 * <li>File deduplication using SHA-256 hashing</li>
 * <li>Result caching with Redis</li>
 * <li>OAuth 2.0 and API Key authentication</li>
 * <li>Rate limiting per client</li>
 * </ul>
 * 
 * @author Invoice OCR Team
 * @version 1.0.0
 */
@SpringBootApplication(exclude = {
        org.springframework.boot.actuate.autoconfigure.security.servlet.ManagementWebSecurityAutoConfiguration.class
})
@EnableAsync
@EnableRetry
public class InvoiceOcrApplication {

    public static void main(String[] args) {
        SpringApplication.run(InvoiceOcrApplication.class, args);
    }
}
