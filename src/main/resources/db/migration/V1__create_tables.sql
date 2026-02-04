-- V1__create_tables.sql
-- Initial database schema for Invoice OCR API

-- Batch Jobs Table
CREATE TABLE batch_jobs (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    batch_id VARCHAR(255) UNIQUE NOT NULL,
    client_id VARCHAR(255) NOT NULL,
    status VARCHAR(50) NOT NULL,
    total_files INTEGER NOT NULL,
    completed_files INTEGER DEFAULT 0,
    failed_files INTEGER DEFAULT 0,
    callback_url TEXT,
    webhook_secret VARCHAR(255),
    extract_line_items BOOLEAN DEFAULT TRUE,
    categorize_items BOOLEAN DEFAULT TRUE,
    created_at TIMESTAMP DEFAULT NOW(),
    started_at TIMESTAMP,
    completed_at TIMESTAMP,
    estimated_completion TIMESTAMP
);

-- Invoice Files Table
CREATE TABLE invoice_files (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    file_id VARCHAR(255) UNIQUE NOT NULL,
    batch_id UUID REFERENCES batch_jobs(id) ON DELETE CASCADE,
    file_name VARCHAR(500) NOT NULL,
    file_hash VARCHAR(64) NOT NULL,
    file_size_bytes BIGINT,
    mime_type VARCHAR(100),
    gcs_uri TEXT,
    status VARCHAR(50) NOT NULL,
    processing_time_ms BIGINT,
    error_code VARCHAR(100),
    error_message TEXT,
    created_at TIMESTAMP DEFAULT NOW(),
    processed_at TIMESTAMP
);

-- Processed Invoices Table
CREATE TABLE processed_invoices (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    file_id UUID NOT NULL REFERENCES invoice_files(id) ON DELETE CASCADE,
    invoice_number VARCHAR(255),
    invoice_date DATE,
    due_date DATE,
    vendor_name VARCHAR(500),
    vendor_address VARCHAR(1000),
    vendor_tax_id VARCHAR(100),
    vendor_email VARCHAR(255),
    vendor_phone VARCHAR(50),
    customer_name VARCHAR(500),
    customer_address VARCHAR(1000),
    customer_contact VARCHAR(255),
    subtotal DECIMAL(15, 2),
    tax_amount DECIMAL(15, 2),
    total_amount DECIMAL(15, 2),
    currency VARCHAR(3),
    payment_terms VARCHAR(255),
    ocr_confidence DECIMAL(3, 2),
    extraction_confidence DECIMAL(3, 2),
    categorization_confidence DECIMAL(3, 2),
    overall_confidence DECIMAL(3, 2),
    requires_review BOOLEAN DEFAULT FALSE,
    invoice_data JSONB,
    created_at TIMESTAMP DEFAULT NOW()
);

-- Line Items Table
CREATE TABLE line_items (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    invoice_id UUID NOT NULL REFERENCES processed_invoices(id) ON DELETE CASCADE,
    line_number INTEGER,
    description TEXT,
    quantity DECIMAL(10, 2),
    unit_price DECIMAL(15, 2),
    total DECIMAL(15, 2),
    category VARCHAR(255),
    subcategory VARCHAR(255),
    tax_rate DECIMAL(5, 4),
    product_code VARCHAR(100),
    unit_of_measure VARCHAR(50)
);

-- API Keys Table
CREATE TABLE api_keys (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    client_id VARCHAR(255) UNIQUE NOT NULL,
    api_key VARCHAR(255) UNIQUE NOT NULL,
    client_name VARCHAR(500),
    is_active BOOLEAN DEFAULT TRUE,
    rate_limit_per_minute INTEGER DEFAULT 100,
    allowed_origins VARCHAR(2000),
    description VARCHAR(1000),
    created_at TIMESTAMP DEFAULT NOW(),
    expires_at TIMESTAMP,
    last_used_at TIMESTAMP
);

-- Audit Logs Table
CREATE TABLE audit_logs (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    client_id VARCHAR(255),
    endpoint VARCHAR(255),
    method VARCHAR(10),
    status_code INTEGER,
    request_body TEXT,
    response_body TEXT,
    processing_time_ms BIGINT,
    ip_address VARCHAR(45),
    user_agent VARCHAR(500),
    error_message VARCHAR(2000),
    created_at TIMESTAMP DEFAULT NOW()
);
