-- V2__create_indexes.sql
-- Performance indexes for Invoice OCR API

-- Batch Jobs Indexes
CREATE INDEX idx_batch_jobs_batch_id ON batch_jobs(batch_id);
CREATE INDEX idx_batch_jobs_status ON batch_jobs(status);
CREATE INDEX idx_batch_jobs_client_id ON batch_jobs(client_id);
CREATE INDEX idx_batch_jobs_created_at ON batch_jobs(created_at DESC);

-- Invoice Files Indexes
CREATE INDEX idx_invoice_files_file_id ON invoice_files(file_id);
CREATE INDEX idx_invoice_files_file_hash ON invoice_files(file_hash);
CREATE INDEX idx_invoice_files_batch_id ON invoice_files(batch_id);
CREATE INDEX idx_invoice_files_status ON invoice_files(status);
CREATE INDEX idx_invoice_files_created_at ON invoice_files(created_at DESC);

-- Processed Invoices Indexes
CREATE INDEX idx_processed_invoices_file_id ON processed_invoices(file_id);
CREATE INDEX idx_processed_invoices_invoice_number ON processed_invoices(invoice_number);
CREATE INDEX idx_processed_invoices_vendor_name ON processed_invoices(vendor_name);
CREATE INDEX idx_processed_invoices_invoice_date ON processed_invoices(invoice_date);
CREATE INDEX idx_processed_invoices_overall_confidence ON processed_invoices(overall_confidence);
CREATE INDEX idx_processed_invoices_requires_review ON processed_invoices(requires_review) WHERE requires_review = TRUE;

-- Line Items Indexes
CREATE INDEX idx_line_items_invoice_id ON line_items(invoice_id);
CREATE INDEX idx_line_items_category ON line_items(category);
CREATE INDEX idx_line_items_subcategory ON line_items(subcategory);

-- API Keys Indexes
CREATE INDEX idx_api_keys_api_key ON api_keys(api_key);
CREATE INDEX idx_api_keys_client_id ON api_keys(client_id);
CREATE INDEX idx_api_keys_is_active ON api_keys(is_active) WHERE is_active = TRUE;

-- Audit Logs Indexes
CREATE INDEX idx_audit_logs_client_id ON audit_logs(client_id);
CREATE INDEX idx_audit_logs_created_at ON audit_logs(created_at DESC);
CREATE INDEX idx_audit_logs_endpoint ON audit_logs(endpoint);
CREATE INDEX idx_audit_logs_status_code ON audit_logs(status_code);

-- JSONB Index for invoice_data
CREATE INDEX idx_processed_invoices_invoice_data ON processed_invoices USING GIN (invoice_data);
