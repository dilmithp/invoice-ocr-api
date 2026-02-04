package com.invoiceocr.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Contact;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.info.License;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import io.swagger.v3.oas.annotations.servers.Server;
import org.springframework.context.annotation.Configuration;

/**
 * OpenAPI/Swagger documentation configuration.
 */
@Configuration
@OpenAPIDefinition(info = @Info(title = "Invoice OCR Processing API", version = "1.0.0", description = """
    A production-ready RESTful API for invoice processing using Google Document AI for OCR
    and OpenAI GPT-4o for data optimization and categorization.

    ## Features
    - Single invoice processing (synchronous)
    - Batch invoice processing (asynchronous)
    - Automatic expense categorization
    - File deduplication
    - Webhook notifications

    ## Authentication
    All endpoints require Bearer token authentication unless otherwise specified.
    """, contact = @Contact(name = "API Support", email = "support@invoiceocr.com"), license = @License(name = "Apache 2.0", url = "https://www.apache.org/licenses/LICENSE-2.0")), servers = {
    @Server(url = "/", description = "Current environment")
})
@SecurityScheme(name = "bearerAuth", type = SecuritySchemeType.HTTP, scheme = "bearer", bearerFormat = "JWT", description = "JWT Authorization header using the Bearer scheme")
public class OpenApiConfig {
}
