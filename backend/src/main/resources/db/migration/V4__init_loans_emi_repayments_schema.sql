-- Finova Phase 4 Schema: Disbursed Loans, EMI Amortization Schedules & Loan Repayments

CREATE TABLE loans (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    loan_number VARCHAR(40) NOT NULL UNIQUE,
    application_id UUID NOT NULL UNIQUE REFERENCES loan_applications(id) ON DELETE RESTRICT,
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE RESTRICT,
    loan_type_id UUID NOT NULL REFERENCES loan_types(id) ON DELETE RESTRICT,
    disbursement_account_id UUID NOT NULL REFERENCES bank_accounts(id) ON DELETE RESTRICT,
    repayment_account_id UUID NOT NULL REFERENCES bank_accounts(id) ON DELETE RESTRICT,
    loan_name VARCHAR(100) NOT NULL,
    principal_amount NUMERIC(19, 2) NOT NULL,
    annual_interest_rate NUMERIC(6, 2) NOT NULL,
    tenure_months INT NOT NULL,
    monthly_emi NUMERIC(19, 2) NOT NULL,
    total_interest_payable NUMERIC(19, 2) NOT NULL,
    total_payable NUMERIC(19, 2) NOT NULL,
    outstanding_principal NUMERIC(19, 2) NOT NULL,
    total_principal_paid NUMERIC(19, 2) NOT NULL DEFAULT 0.00,
    total_interest_paid NUMERIC(19, 2) NOT NULL DEFAULT 0.00,
    total_penalty_paid NUMERIC(19, 2) NOT NULL DEFAULT 0.00,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    auto_debit_enabled BOOLEAN NOT NULL DEFAULT FALSE,
    auto_debit_consent_at TIMESTAMPTZ,
    disbursed_by_user_id UUID REFERENCES users(id) ON DELETE SET NULL,
    disbursement_transaction_id UUID REFERENCES transactions(id) ON DELETE SET NULL,
    disbursed_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    closed_at TIMESTAMPTZ,
    closure_type VARCHAR(30),
    next_due_date DATE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_loans_principal CHECK (principal_amount > 0.00),
    CONSTRAINT chk_loans_rate CHECK (annual_interest_rate >= 0.00),
    CONSTRAINT chk_loans_tenure CHECK (tenure_months > 0),
    CONSTRAINT chk_loans_emi CHECK (monthly_emi > 0.00),
    CONSTRAINT chk_loans_outstanding CHECK (outstanding_principal >= 0.00),
    CONSTRAINT chk_loans_status CHECK (status IN ('ACTIVE', 'CLOSED')),
    CONSTRAINT chk_loans_closure_type CHECK (closure_type IS NULL OR closure_type IN ('NORMAL', 'EARLY_CLOSURE'))
);

CREATE INDEX idx_loans_user_id ON loans (user_id, created_at DESC);
CREATE INDEX idx_loans_status ON loans (status);
CREATE INDEX idx_loans_auto_debit ON loans (auto_debit_enabled, status);

CREATE TABLE emi_schedules (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    loan_id UUID NOT NULL REFERENCES loans(id) ON DELETE CASCADE,
    installment_number INT NOT NULL,
    due_date DATE NOT NULL,
    opening_principal NUMERIC(19, 2) NOT NULL,
    emi_amount NUMERIC(19, 2) NOT NULL,
    principal_component NUMERIC(19, 2) NOT NULL,
    interest_component NUMERIC(19, 2) NOT NULL,
    closing_principal NUMERIC(19, 2) NOT NULL,
    penalty_amount NUMERIC(19, 2) NOT NULL DEFAULT 0.00,
    paid_amount NUMERIC(19, 2) NOT NULL DEFAULT 0.00,
    status VARCHAR(20) NOT NULL DEFAULT 'UPCOMING',
    paid_at TIMESTAMPTZ,
    reminder_sent BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uq_emi_loan_installment UNIQUE (loan_id, installment_number),
    CONSTRAINT chk_emi_installment_no CHECK (installment_number > 0),
    CONSTRAINT chk_emi_amount CHECK (emi_amount > 0.00),
    CONSTRAINT chk_emi_principal_comp CHECK (principal_component >= 0.00),
    CONSTRAINT chk_emi_interest_comp CHECK (interest_component >= 0.00),
    CONSTRAINT chk_emi_closing_principal CHECK (closing_principal >= 0.00),
    CONSTRAINT chk_emi_penalty CHECK (penalty_amount >= 0.00),
    CONSTRAINT chk_emi_paid_amount CHECK (paid_amount >= 0.00),
    CONSTRAINT chk_emi_status CHECK (status IN ('UPCOMING', 'DUE', 'PAID', 'OVERDUE'))
);

CREATE INDEX idx_emi_schedules_loan_id ON emi_schedules (loan_id, installment_number);
CREATE INDEX idx_emi_schedules_status_due ON emi_schedules (status, due_date);

CREATE TABLE loan_payments (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    payment_reference VARCHAR(40) NOT NULL UNIQUE,
    idempotency_key VARCHAR(120),
    loan_id UUID NOT NULL REFERENCES loans(id) ON DELETE RESTRICT,
    emi_schedule_id UUID REFERENCES emi_schedules(id) ON DELETE RESTRICT,
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE RESTRICT,
    bank_account_id UUID NOT NULL REFERENCES bank_accounts(id) ON DELETE RESTRICT,
    transaction_id UUID NOT NULL REFERENCES transactions(id) ON DELETE RESTRICT,
    payment_mode VARCHAR(30) NOT NULL,
    principal_paid NUMERIC(19, 2) NOT NULL DEFAULT 0.00,
    interest_paid NUMERIC(19, 2) NOT NULL DEFAULT 0.00,
    penalty_paid NUMERIC(19, 2) NOT NULL DEFAULT 0.00,
    total_paid NUMERIC(19, 2) NOT NULL,
    paid_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_loan_payments_mode CHECK (payment_mode IN ('MANUAL_EMI', 'AUTO_DEBIT', 'EARLY_CLOSURE')),
    CONSTRAINT chk_loan_payments_total CHECK (total_paid > 0.00),
    CONSTRAINT uq_loan_payments_user_idempotency UNIQUE (user_id, idempotency_key)
);

CREATE INDEX idx_loan_payments_loan_id ON loan_payments (loan_id, paid_at DESC);
CREATE INDEX idx_loan_payments_user_id ON loan_payments (user_id, paid_at DESC);
