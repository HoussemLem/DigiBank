-- ==========================================================
-- PostgreSQL DDL Schema for DigiBank Loan & Credit Service
-- Database: loan_db
-- ==========================================================

CREATE TABLE IF NOT EXISTS loan_products (
    id BIGSERIAL PRIMARY KEY,
    code VARCHAR(50) NOT NULL UNIQUE,
    name VARCHAR(100) NOT NULL,
    interest_rate NUMERIC(5, 2) NOT NULL,
    min_amount NUMERIC(15, 2) NOT NULL,
    max_amount NUMERIC(15, 2) NOT NULL,
    min_duration_months INT NOT NULL,
    max_duration_months INT NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE
);

CREATE TABLE IF NOT EXISTS loan_applications (
    id BIGSERIAL PRIMARY KEY,
    product_id BIGINT NOT NULL REFERENCES loan_products(id),
    applicant_id BIGINT NOT NULL,
    account_id BIGINT NOT NULL,
    previous_application_id BIGINT,
    requested_amount NUMERIC(15, 2) NOT NULL,
    duration_months INT NOT NULL,
    purpose VARCHAR(255),
    monthly_payment NUMERIC(15, 2),
    status VARCHAR(30) NOT NULL,
    submitted_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    decided_at TIMESTAMP
);

CREATE TABLE IF NOT EXISTS loan_application_history (
    id BIGSERIAL PRIMARY KEY,
    application_id BIGINT NOT NULL REFERENCES loan_applications(id) ON DELETE CASCADE,
    previous_status VARCHAR(30),
    new_status VARCHAR(30) NOT NULL,
    failed_criteria VARCHAR(100),
    message VARCHAR(500),
    can_reapply BOOLEAN NOT NULL DEFAULT TRUE,
    changed_by VARCHAR(100),
    changed_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS loan_decisions (
    id BIGSERIAL PRIMARY KEY,
    application_id BIGINT NOT NULL UNIQUE REFERENCES loan_applications(id) ON DELETE CASCADE,
    agent_id BIGINT NOT NULL,
    approved BOOLEAN NOT NULL,
    comment VARCHAR(500),
    decided_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS loan_items (
    id BIGSERIAL PRIMARY KEY,
    product_id BIGINT NOT NULL REFERENCES loan_products(id),
    application_id BIGINT NOT NULL UNIQUE REFERENCES loan_applications(id),
    account_id BIGINT NOT NULL,
    contract_number VARCHAR(100) NOT NULL UNIQUE,
    principal NUMERIC(15, 2) NOT NULL,
    interest_rate NUMERIC(5, 2) NOT NULL,
    remaining_balance NUMERIC(15, 2) NOT NULL,
    start_date DATE NOT NULL,
    end_date DATE NOT NULL,
    status VARCHAR(30) NOT NULL
);

CREATE TABLE IF NOT EXISTS loan_installments (
    id BIGSERIAL PRIMARY KEY,
    loan_item_id BIGINT NOT NULL REFERENCES loan_items(id) ON DELETE CASCADE,
    installment_number INT NOT NULL,
    due_date DATE NOT NULL,
    amount NUMERIC(15, 2) NOT NULL,
    principal_part NUMERIC(15, 2) NOT NULL,
    interest_part NUMERIC(15, 2) NOT NULL,
    status VARCHAR(30) NOT NULL,
    paid_at DATE
);

CREATE TABLE IF NOT EXISTS loan_outbox_events (
    id BIGSERIAL PRIMARY KEY,
    aggregate_type VARCHAR(50) NOT NULL,
    aggregate_id VARCHAR(50) NOT NULL,
    event_type VARCHAR(100) NOT NULL,
    idempotency_key VARCHAR(100) NOT NULL UNIQUE,
    payload TEXT NOT NULL,
    status VARCHAR(30) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    processed_at TIMESTAMP,
    retry_count INT NOT NULL DEFAULT 0,
    error_message VARCHAR(1000)
);

-- Indexes for performance
CREATE INDEX IF NOT EXISTS idx_loan_app_applicant ON loan_applications(applicant_id);
CREATE INDEX IF NOT EXISTS idx_loan_app_status ON loan_applications(status);
CREATE INDEX IF NOT EXISTS idx_loan_item_account ON loan_items(account_id);
CREATE INDEX IF NOT EXISTS idx_loan_item_status ON loan_items(status);
CREATE INDEX IF NOT EXISTS idx_installment_due_status ON loan_installments(status, due_date);
CREATE INDEX IF NOT EXISTS idx_outbox_status ON loan_outbox_events(status, created_at);
