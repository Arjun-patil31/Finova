-- Finova Phase 2 Schema: Bank Accounts, Ledger Accounts, Ledger Entries, Beneficiaries & Transactions

CREATE TABLE bank_accounts (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE RESTRICT,
    account_number VARCHAR(24) NOT NULL UNIQUE,
    ifsc_code VARCHAR(20) NOT NULL,
    account_type VARCHAR(20) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    balance NUMERIC(19, 2) NOT NULL DEFAULT 0.00,
    currency VARCHAR(3) NOT NULL DEFAULT 'INR',
    daily_transfer_limit NUMERIC(19, 2) NOT NULL DEFAULT 100000.00,
    closed_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_bank_accounts_type CHECK (account_type IN ('SAVINGS', 'CURRENT')),
    CONSTRAINT chk_bank_accounts_status CHECK (status IN ('ACTIVE', 'INACTIVE', 'FROZEN', 'CLOSED')),
    CONSTRAINT chk_bank_accounts_balance CHECK (balance >= 0.00),
    CONSTRAINT chk_bank_accounts_limit CHECK (daily_transfer_limit >= 0.00),
    CONSTRAINT chk_bank_accounts_currency CHECK (currency = 'INR')
);

CREATE INDEX idx_bank_accounts_user_id ON bank_accounts (user_id);
CREATE INDEX idx_bank_accounts_status ON bank_accounts (status);
CREATE INDEX idx_bank_accounts_account_number ON bank_accounts (account_number);

CREATE TABLE ledger_accounts (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    bank_account_id UUID UNIQUE REFERENCES bank_accounts(id) ON DELETE RESTRICT,
    ledger_code VARCHAR(50) NOT NULL UNIQUE,
    account_name VARCHAR(120) NOT NULL,
    ledger_type VARCHAR(30) NOT NULL,
    currency VARCHAR(3) NOT NULL DEFAULT 'INR',
    balance NUMERIC(19, 2) NOT NULL DEFAULT 0.00,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_ledger_accounts_type CHECK (ledger_type IN (
        'CUSTOMER_LIABILITY', 'SYSTEM_CASH_CLEARING', 'SYSTEM_LOAN_POOL', 'SYSTEM_REVENUE'
    )),
    CONSTRAINT chk_ledger_accounts_currency CHECK (currency = 'INR')
);

CREATE INDEX idx_ledger_accounts_bank_account_id ON ledger_accounts (bank_account_id);

-- Internal simulated system ledger accounts for double-entry accounting
INSERT INTO ledger_accounts (ledger_code, account_name, ledger_type, currency, balance) VALUES
    ('SYS_CASH_CLEARING', 'Finova Simulated Cash Clearing Vault', 'SYSTEM_CASH_CLEARING', 'INR', 0.00),
    ('SYS_LOAN_DISBURSEMENT', 'Finova Simulated Loan Disbursement Pool', 'SYSTEM_LOAN_POOL', 'INR', 0.00),
    ('SYS_INTEREST_INCOME', 'Finova Simulated Interest Revenue', 'SYSTEM_REVENUE', 'INR', 0.00);

CREATE TABLE beneficiaries (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    owner_user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    beneficiary_name VARCHAR(120) NOT NULL,
    account_number VARCHAR(24) NOT NULL,
    ifsc_code VARCHAR(20) NOT NULL,
    nickname VARCHAR(60),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_beneficiary_owner_account UNIQUE (owner_user_id, account_number)
);

CREATE INDEX idx_beneficiaries_owner_user_id ON beneficiaries (owner_user_id);

CREATE TABLE transactions (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    reference_number VARCHAR(40) NOT NULL UNIQUE,
    idempotency_key VARCHAR(120),
    idempotency_payload_hash VARCHAR(64),
    initiated_by_user_id UUID REFERENCES users(id) ON DELETE SET NULL,
    source_account_id UUID REFERENCES bank_accounts(id) ON DELETE RESTRICT,
    destination_account_id UUID REFERENCES bank_accounts(id) ON DELETE RESTRICT,
    transaction_type VARCHAR(30) NOT NULL,
    status VARCHAR(20) NOT NULL,
    amount NUMERIC(19, 2) NOT NULL,
    currency VARCHAR(3) NOT NULL DEFAULT 'INR',
    category VARCHAR(40) NOT NULL DEFAULT 'GENERAL',
    description VARCHAR(255),
    failure_reason VARCHAR(255),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    completed_at TIMESTAMPTZ,
    CONSTRAINT chk_transactions_type CHECK (transaction_type IN (
        'DEPOSIT', 'WITHDRAWAL', 'TRANSFER', 'LOAN_DISBURSEMENT', 'EMI_PAYMENT', 'INTEREST', 'REFUND'
    )),
    CONSTRAINT chk_transactions_status CHECK (status IN ('PENDING', 'SUCCESS', 'FAILED', 'REVERSED')),
    CONSTRAINT chk_transactions_amount CHECK (amount > 0.00),
    CONSTRAINT chk_transactions_currency CHECK (currency = 'INR'),
    CONSTRAINT uq_transactions_user_idempotency UNIQUE (initiated_by_user_id, idempotency_key)
);

CREATE INDEX idx_transactions_source_account ON transactions (source_account_id, created_at DESC);
CREATE INDEX idx_transactions_dest_account ON transactions (destination_account_id, created_at DESC);
CREATE INDEX idx_transactions_user ON transactions (initiated_by_user_id, created_at DESC);
CREATE INDEX idx_transactions_type ON transactions (transaction_type);
CREATE INDEX idx_transactions_status ON transactions (status);

CREATE TABLE ledger_entries (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    transaction_id UUID NOT NULL REFERENCES transactions(id) ON DELETE RESTRICT,
    ledger_account_id UUID NOT NULL REFERENCES ledger_accounts(id) ON DELETE RESTRICT,
    entry_type VARCHAR(10) NOT NULL,
    amount NUMERIC(19, 2) NOT NULL,
    currency VARCHAR(3) NOT NULL DEFAULT 'INR',
    balance_after NUMERIC(19, 2) NOT NULL,
    description VARCHAR(255),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_ledger_entry_type CHECK (entry_type IN ('DEBIT', 'CREDIT')),
    CONSTRAINT chk_ledger_amount CHECK (amount > 0.00),
    CONSTRAINT chk_ledger_currency CHECK (currency = 'INR')
);

CREATE INDEX idx_ledger_entries_transaction_id ON ledger_entries (transaction_id);
CREATE INDEX idx_ledger_entries_account_id ON ledger_entries (ledger_account_id, created_at DESC);
