-- Connect to loan_db
\c loan_db;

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

CREATE INDEX IF NOT EXISTS idx_loan_app_applicant ON loan_applications(applicant_id);
CREATE INDEX IF NOT EXISTS idx_loan_app_status ON loan_applications(status);
CREATE INDEX IF NOT EXISTS idx_loan_item_account ON loan_items(account_id);
CREATE INDEX IF NOT EXISTS idx_loan_item_status ON loan_items(status);
CREATE INDEX IF NOT EXISTS idx_installment_due_status ON loan_installments(status, due_date);
CREATE INDEX IF NOT EXISTS idx_outbox_status ON loan_outbox_events(status, created_at);

-- 1. LOAN PRODUCTS
INSERT INTO loan_products (id, code, name, interest_rate, min_amount, max_amount, min_duration_months, max_duration_months, active)
VALUES 
    (1, 'PERSO_01', 'Prêt Personnel Express', 5.50, 1000.00, 25000.00, 6, 48, TRUE),
    (2, 'AUTO_01', 'Crédit Auto & Mobilité', 4.25, 5000.00, 60000.00, 12, 72, TRUE),
    (3, 'HABITAT_01', 'Crédit Immobilier Habitat', 3.80, 20000.00, 300000.00, 24, 300, TRUE),
    (4, 'RENO_01', 'Prêt Travaux & Éco-Rénovation', 4.50, 2500.00, 50000.00, 12, 84, TRUE),
    (5, 'STUDENT_01', 'Prêt Étudiant DigiAvenir', 2.90, 1000.00, 30000.00, 12, 120, TRUE),
    (6, 'PRO_OLD_01', 'Prêt Professionnel Archivé (Inactif)', 6.20, 5000.00, 80000.00, 12, 60, FALSE)
ON CONFLICT (id) DO UPDATE SET 
    code = EXCLUDED.code,
    name = EXCLUDED.name,
    interest_rate = EXCLUDED.interest_rate,
    min_amount = EXCLUDED.min_amount,
    max_amount = EXCLUDED.max_amount,
    min_duration_months = EXCLUDED.min_duration_months,
    max_duration_months = EXCLUDED.max_duration_months,
    active = EXCLUDED.active;

-- 2. LOAN APPLICATIONS
INSERT INTO loan_applications (id, product_id, applicant_id, account_id, previous_application_id, requested_amount, duration_months, purpose, monthly_payment, status, submitted_at, decided_at)
VALUES 
    (1, 1, 101, 1001, NULL, 10000.00, 12, 'Rénovation cuisine', 858.30, 'SUBMITTED', '2026-11-18 10:00:00', NULL),
    (2, 2, 102, 1002, NULL, 25000.00, 36, 'Achat véhicule hybride', 740.75, 'UNDER_REVIEW', '2026-11-17 14:30:00', NULL),
    (3, 1, 103, 1003, NULL, 35000.00, 24, 'Voyage autour du monde', 0.00, 'INELIGIBLE', '2026-11-16 09:15:00', NULL),
    (4, 1, 104, 1004, NULL, 8000.00, 12, 'Trésorerie personnelle', 686.64, 'REJECTED', '2026-11-15 11:00:00', '2026-11-15 16:00:00'),
    (5, 3, 105, 1005, NULL, 150000.00, 180, 'Achat appartement T3', 1095.34, 'WITHDRAWN', '2026-11-10 15:00:00', '2026-11-11 10:00:00'),
    (6, 2, 101, 1001, NULL, 24000.00, 24, 'Achat SUV Familial', 1045.09, 'APPROVED', '2026-01-01 10:00:00', '2026-01-02 09:00:00'),
    (7, 1, 102, 1002, NULL, 5000.00, 12, 'Matériel informatique', 429.15, 'APPROVED', '2026-02-01 10:00:00', '2026-02-02 11:00:00'),
    (8, 1, 103, 1003, NULL, 3000.00, 6, 'Frais d installation', 508.06, 'APPROVED', '2025-06-01 10:00:00', '2025-06-02 14:00:00')
ON CONFLICT (id) DO UPDATE SET 
    status = EXCLUDED.status,
    requested_amount = EXCLUDED.requested_amount,
    monthly_payment = EXCLUDED.monthly_payment;

-- 3. APPLICATION STATUS HISTORY
INSERT INTO loan_application_history (id, application_id, previous_status, new_status, failed_criteria, message, can_reapply, changed_by, changed_at)
VALUES 
    (1, 1, NULL, 'SUBMITTED', NULL, 'Demande soumise avec succès par le client.', TRUE, 'client1', '2026-11-18 10:00:00'),
    (2, 2, NULL, 'SUBMITTED', NULL, 'Demande soumise avec succès par le client.', TRUE, 'client2', '2026-11-17 14:30:00'),
    (3, 2, 'SUBMITTED', 'UNDER_REVIEW', NULL, 'Dossier pris en charge par l agent pour étude de risque.', TRUE, 'agent1', '2026-11-17 15:00:00'),
    (4, 3, NULL, 'SUBMITTED', NULL, 'Demande soumise par le client.', TRUE, 'client3', '2026-11-16 09:15:00'),
    (5, 3, 'SUBMITTED', 'INELIGIBLE', 'AMOUNT_EXCEEDS_MAX', 'Le montant demandé (35 000 EUR) dépasse le plafond autorisé de 25 000 EUR pour ce produit.', TRUE, 'SYSTEM', '2026-11-16 09:15:01'),
    (6, 4, NULL, 'SUBMITTED', NULL, 'Demande soumise par le client.', TRUE, 'client4', '2026-11-15 11:00:00'),
    (7, 4, 'SUBMITTED', 'UNDER_REVIEW', NULL, 'Dossier pris en charge par l agent.', TRUE, 'agent1', '2026-11-15 11:30:00'),
    (8, 4, 'UNDER_REVIEW', 'REJECTED', 'DEBT_RATIO_EXCEEDED', 'Taux d endettement trop élevé (> 42%) après analyse des charges mensuelles.', TRUE, 'agent1', '2026-11-15 16:00:00'),
    (9, 5, NULL, 'SUBMITTED', NULL, 'Demande de crédit immobilier soumise.', TRUE, 'client5', '2026-11-10 15:00:00'),
    (10, 5, 'SUBMITTED', 'WITHDRAWN', NULL, 'Demande annulée et retirée par le client.', TRUE, 'client5', '2026-11-11 10:00:00'),
    (11, 6, NULL, 'SUBMITTED', NULL, 'Demande de crédit auto soumise.', TRUE, 'client1', '2026-01-01 10:00:00'),
    (12, 6, 'SUBMITTED', 'UNDER_REVIEW', NULL, 'Prise en charge agent.', TRUE, 'agent1', '2026-01-01 14:00:00'),
    (13, 6, 'UNDER_REVIEW', 'APPROVED', NULL, 'Dossier solvable, solvabilité et KYC confirmés. Prêt accordé.', FALSE, 'agent1', '2026-01-02 09:00:00'),
    (14, 7, NULL, 'SUBMITTED', NULL, 'Demande soumise.', TRUE, 'client2', '2026-02-01 10:00:00'),
    (15, 7, 'SUBMITTED', 'UNDER_REVIEW', NULL, 'Prise en charge agent.', TRUE, 'agent1', '2026-02-01 11:00:00'),
    (16, 7, 'UNDER_REVIEW', 'APPROVED', NULL, 'Accord de financement accordé.', FALSE, 'agent1', '2026-02-02 11:00:00'),
    (17, 8, NULL, 'SUBMITTED', NULL, 'Demande soumise.', TRUE, 'client3', '2025-06-01 10:00:00'),
    (18, 8, 'SUBMITTED', 'APPROVED', NULL, 'Accord direct accordé.', FALSE, 'agent1', '2025-06-02 14:00:00')
ON CONFLICT (id) DO NOTHING;

-- 4. LOAN DECISIONS
INSERT INTO loan_decisions (id, application_id, agent_id, approved, comment, decided_at)
VALUES 
    (1, 4, 201, FALSE, 'Taux d endettement trop élevé (> 42%) suite à l étude des relevés bancaires.', '2026-11-15 16:00:00'),
    (2, 6, 201, TRUE, 'Profil client exemplaire, KYC vérifié avec succès, solvabilité confirmée. Accordé.', '2026-01-02 09:00:00'),
    (3, 7, 201, TRUE, 'Accord de financement validé.', '2026-02-02 11:00:00'),
    (4, 8, 201, TRUE, 'Financement court terme approuvé.', '2025-06-02 14:00:00')
ON CONFLICT (application_id) DO UPDATE SET 
    approved = EXCLUDED.approved,
    comment = EXCLUDED.comment;

-- 5. LOAN ITEMS (Contracts)
INSERT INTO loan_items (id, product_id, application_id, account_id, contract_number, principal, interest_rate, remaining_balance, start_date, end_date, status)
VALUES 
    (1, 2, 6, 1001, 'LN-2026-0001', 24000.00, 4.25, 16000.00, '2026-01-01', '2028-01-01', 'ACTIVE'),
    (2, 1, 7, 1002, 'LN-2026-0002', 5000.00, 5.50, 5000.00, '2026-02-01', '2027-02-01', 'PENDING_DISBURSEMENT'),
    (3, 1, 8, 1003, 'LN-2025-0003', 3000.00, 5.50, 0.00, '2025-06-01', '2025-12-01', 'CLOSED')
ON CONFLICT (id) DO UPDATE SET 
    remaining_balance = EXCLUDED.remaining_balance,
    status = EXCLUDED.status;

-- 6. INSTALLMENTS (Échéanciers)
INSERT INTO loan_installments (id, loan_item_id, installment_number, due_date, amount, principal_part, interest_part, status, paid_at)
VALUES 
    (1, 1, 1, '2026-02-01', 1045.09, 960.09, 85.00, 'PAID', '2026-02-01'),
    (2, 1, 2, '2026-03-01', 1045.09, 963.49, 81.60, 'PAID', '2026-03-01'),
    (3, 1, 3, '2026-04-01', 1045.09, 966.90, 78.19, 'PAID', '2026-04-01'),
    (4, 1, 4, '2026-10-01', 1045.09, 970.33, 74.76, 'LATE', NULL),
    (5, 1, 5, '2026-11-01', 1045.09, 973.77, 71.32, 'LATE', NULL),
    (6, 1, 6, '2026-12-01', 1045.09, 977.22, 67.87, 'PENDING', NULL),
    (7, 1, 7, '2027-01-01', 1045.09, 980.68, 64.41, 'PENDING', NULL),
    (8, 1, 8, '2027-02-01', 1045.09, 984.15, 60.94, 'PENDING', NULL),
    (9, 1, 9, '2027-03-01', 1045.09, 987.63, 57.46, 'PENDING', NULL),
    (10, 1, 10, '2027-04-01', 1045.09, 991.13, 53.96, 'PENDING', NULL),
    (11, 1, 11, '2027-05-01', 1045.09, 994.64, 50.45, 'PENDING', NULL),
    (12, 1, 12, '2027-06-01', 1045.09, 998.16, 46.93, 'PENDING', NULL),
    (13, 2, 1, '2026-03-01', 429.15, 406.23, 22.92, 'PENDING', NULL),
    (14, 2, 2, '2026-04-01', 429.15, 408.09, 21.06, 'PENDING', NULL),
    (15, 2, 3, '2026-05-01', 429.15, 409.96, 19.19, 'PENDING', NULL),
    (16, 2, 4, '2026-06-01', 429.15, 411.84, 17.31, 'PENDING', NULL),
    (17, 2, 5, '2026-07-01', 429.15, 413.73, 15.42, 'PENDING', NULL),
    (18, 2, 6, '2026-08-01', 429.15, 415.63, 13.52, 'PENDING', NULL),
    (19, 3, 1, '2025-07-01', 508.06, 494.31, 13.75, 'PAID', '2025-07-01'),
    (20, 3, 2, '2025-08-01', 508.06, 496.58, 11.48, 'PAID', '2025-08-01'),
    (21, 3, 3, '2025-09-01', 508.06, 498.85, 9.21, 'PAID', '2025-09-01'),
    (22, 3, 4, '2025-10-01', 508.06, 501.14, 6.92, 'PAID', '2025-10-01'),
    (23, 3, 5, '2025-11-01', 508.06, 503.44, 4.62, 'PAID', '2025-11-01'),
    (24, 3, 6, '2025-12-01', 508.06, 505.68, 2.38, 'PAID', '2025-12-01')
ON CONFLICT (id) DO UPDATE SET 
    status = EXCLUDED.status,
    paid_at = EXCLUDED.paid_at;

-- 7. OUTBOX EVENTS
INSERT INTO loan_outbox_events (id, aggregate_type, aggregate_id, event_type, idempotency_key, payload, status, created_at, processed_at, retry_count)
VALUES 
    (1, 'LOAN_APPLICATION', '6', 'LOAN_APPROVED', 'outbox-seed-app-6', '{"applicationId":6,"applicantId":101,"accountId":1001,"contractNumber":"LN-2026-0001","amount":24000.00}', 'SENT', '2026-01-02 09:00:00', '2026-01-02 09:00:02', 0),
    (2, 'LOAN_ITEM', '1', 'LOAN_DISBURSED', 'outbox-seed-item-1', '{"loanItemId":1,"accountId":1001,"contractNumber":"LN-2026-0001","amount":24000.00}', 'SENT', '2026-01-02 09:05:00', '2026-01-02 09:05:01', 0)
ON CONFLICT (id) DO NOTHING;

-- 8. RESET AUTO-INCREMENT SEQUENCES
SELECT setval('loan_products_id_seq', (SELECT COALESCE(MAX(id), 1) FROM loan_products));
SELECT setval('loan_applications_id_seq', (SELECT COALESCE(MAX(id), 1) FROM loan_applications));
SELECT setval('loan_application_history_id_seq', (SELECT COALESCE(MAX(id), 1) FROM loan_application_history));
SELECT setval('loan_decisions_id_seq', (SELECT COALESCE(MAX(id), 1) FROM loan_decisions));
SELECT setval('loan_items_id_seq', (SELECT COALESCE(MAX(id), 1) FROM loan_items));
SELECT setval('loan_installments_id_seq', (SELECT COALESCE(MAX(id), 1) FROM loan_installments));
SELECT setval('loan_outbox_events_id_seq', (SELECT COALESCE(MAX(id), 1) FROM loan_outbox_events));
