-- Finova Phase 5 & 6 Schema: Fraud Alerts, Support Tickets, Savings Goals, Fixed Deposits & Virtual Cards

CREATE TABLE fraud_alerts (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    alert_reference VARCHAR(40) NOT NULL UNIQUE,
    user_id UUID REFERENCES users(id) ON DELETE SET NULL,
    transaction_id UUID REFERENCES transactions(id) ON DELETE SET NULL,
    rule_code VARCHAR(60) NOT NULL,
    reason VARCHAR(500) NOT NULL,
    severity VARCHAR(20) NOT NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'OPEN',
    resolution_notes VARCHAR(500),
    resolved_by_user_id UUID REFERENCES users(id) ON DELETE SET NULL,
    resolved_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_fraud_severity CHECK (severity IN ('LOW', 'MEDIUM', 'HIGH')),
    CONSTRAINT chk_fraud_status CHECK (status IN (
        'OPEN', 'UNDER_REVIEW', 'RESOLVED_SUSPICIOUS', 'CONFIRMED_FRAUD', 'DISMISSED'
    ))
);

CREATE INDEX idx_fraud_alerts_status ON fraud_alerts (status, created_at DESC);
CREATE INDEX idx_fraud_alerts_severity ON fraud_alerts (severity);
CREATE INDEX idx_fraud_alerts_user ON fraud_alerts (user_id);

CREATE TABLE support_tickets (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    ticket_number VARCHAR(40) NOT NULL UNIQUE,
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    category VARCHAR(40) NOT NULL,
    subject VARCHAR(150) NOT NULL,
    description VARCHAR(2000) NOT NULL,
    priority VARCHAR(20) NOT NULL DEFAULT 'MEDIUM',
    status VARCHAR(30) NOT NULL DEFAULT 'OPEN',
    admin_response VARCHAR(2000),
    assigned_admin_id UUID REFERENCES users(id) ON DELETE SET NULL,
    resolved_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_ticket_category CHECK (category IN ('ACCOUNT', 'TRANSACTION', 'LOAN', 'KYC', 'EMI', 'GENERAL')),
    CONSTRAINT chk_ticket_priority CHECK (priority IN ('LOW', 'MEDIUM', 'HIGH')),
    CONSTRAINT chk_ticket_status CHECK (status IN ('OPEN', 'IN_PROGRESS', 'RESOLVED', 'CLOSED'))
);

CREATE INDEX idx_support_tickets_user ON support_tickets (user_id, created_at DESC);
CREATE INDEX idx_support_tickets_status ON support_tickets (status, created_at DESC);

CREATE TABLE savings_goals (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    linked_account_id UUID REFERENCES bank_accounts(id) ON DELETE SET NULL,
    goal_name VARCHAR(120) NOT NULL,
    target_amount NUMERIC(19, 2) NOT NULL,
    saved_amount NUMERIC(19, 2) NOT NULL DEFAULT 0.00,
    target_date DATE,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_goal_target CHECK (target_amount > 0.00),
    CONSTRAINT chk_goal_saved CHECK (saved_amount >= 0.00),
    CONSTRAINT chk_goal_status CHECK (status IN ('ACTIVE', 'COMPLETED', 'CANCELLED'))
);

CREATE INDEX idx_savings_goals_user ON savings_goals (user_id, created_at DESC);

CREATE TABLE fixed_deposits (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    fd_number VARCHAR(40) NOT NULL UNIQUE,
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE RESTRICT,
    source_account_id UUID NOT NULL REFERENCES bank_accounts(id) ON DELETE RESTRICT,
    principal_amount NUMERIC(19, 2) NOT NULL,
    annual_interest_rate NUMERIC(6, 2) NOT NULL,
    tenure_months INT NOT NULL,
    maturity_amount NUMERIC(19, 2) NOT NULL,
    maturity_date DATE NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    created_transaction_id UUID REFERENCES transactions(id) ON DELETE SET NULL,
    closed_transaction_id UUID REFERENCES transactions(id) ON DELETE SET NULL,
    closed_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_fd_principal CHECK (principal_amount > 0.00),
    CONSTRAINT chk_fd_rate CHECK (annual_interest_rate >= 0.00),
    CONSTRAINT chk_fd_tenure CHECK (tenure_months > 0),
    CONSTRAINT chk_fd_maturity_amt CHECK (maturity_amount > 0.00),
    CONSTRAINT chk_fd_status CHECK (status IN ('ACTIVE', 'MATURED', 'BROKEN'))
);

CREATE INDEX idx_fixed_deposits_user ON fixed_deposits (user_id, created_at DESC);

CREATE TABLE virtual_cards (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    bank_account_id UUID NOT NULL UNIQUE REFERENCES bank_accounts(id) ON DELETE CASCADE,
    masked_card_number VARCHAR(25) NOT NULL UNIQUE,
    card_holder_name VARCHAR(120) NOT NULL,
    expiry_month_year VARCHAR(7) NOT NULL,
    online_payments_enabled BOOLEAN NOT NULL DEFAULT TRUE,
    international_enabled BOOLEAN NOT NULL DEFAULT FALSE,
    contactless_enabled BOOLEAN NOT NULL DEFAULT TRUE,
    frozen BOOLEAN NOT NULL DEFAULT FALSE,
    daily_limit NUMERIC(19, 2) NOT NULL DEFAULT 50000.00,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_vcard_limit CHECK (daily_limit >= 0.00)
);

CREATE INDEX idx_virtual_cards_user ON virtual_cards (user_id);
