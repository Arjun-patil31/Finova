-- Finova Phase 3 Schema: KYC Documents, Loan Types, Loan Applications, Loan Documents, Risk Assessments & Status History

CREATE TABLE kyc_documents (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    category VARCHAR(40) NOT NULL,
    original_filename VARCHAR(255) NOT NULL,
    stored_filename VARCHAR(255) NOT NULL UNIQUE,
    content_type VARCHAR(100) NOT NULL,
    file_size_bytes BIGINT NOT NULL,
    document_number_masked VARCHAR(60),
    status VARCHAR(30) NOT NULL DEFAULT 'PENDING',
    rejection_reason VARCHAR(500),
    reviewed_by_user_id UUID REFERENCES users(id) ON DELETE SET NULL,
    submitted_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    reviewed_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_kyc_category CHECK (category IN (
        'IDENTITY_PROOF', 'ADDRESS_PROOF', 'INCOME_PROOF', 'EMPLOYMENT_PROOF', 'BANK_STATEMENT'
    )),
    CONSTRAINT chk_kyc_doc_status CHECK (status IN ('PENDING', 'VERIFIED', 'REJECTED')),
    CONSTRAINT chk_kyc_file_size CHECK (file_size_bytes > 0)
);

CREATE INDEX idx_kyc_documents_user_id ON kyc_documents (user_id, created_at DESC);
CREATE INDEX idx_kyc_documents_status ON kyc_documents (status);

CREATE TABLE loan_types (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    code VARCHAR(40) NOT NULL UNIQUE,
    name VARCHAR(100) NOT NULL UNIQUE,
    category VARCHAR(40) NOT NULL,
    description VARCHAR(500) NOT NULL,
    min_amount NUMERIC(19, 2) NOT NULL,
    max_amount NUMERIC(19, 2) NOT NULL,
    annual_interest_rate NUMERIC(6, 2) NOT NULL,
    min_monthly_income NUMERIC(19, 2) NOT NULL,
    min_tenure_months INT NOT NULL,
    max_tenure_months INT NOT NULL,
    eligibility_requirements VARCHAR(500) NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_loan_types_category CHECK (category IN (
        'PERSONAL', 'HOME', 'VEHICLE', 'EDUCATION', 'BUSINESS'
    )),
    CONSTRAINT chk_loan_types_amount_range CHECK (min_amount > 0 AND max_amount >= min_amount),
    CONSTRAINT chk_loan_types_rate CHECK (annual_interest_rate >= 0 AND annual_interest_rate <= 40.00),
    CONSTRAINT chk_loan_types_tenure CHECK (min_tenure_months >= 3 AND max_tenure_months >= min_tenure_months)
);

-- Seed the 5 standard simulated Finova loan products
INSERT INTO loan_types (
    code, name, category, description, min_amount, max_amount, annual_interest_rate,
    min_monthly_income, min_tenure_months, max_tenure_months, eligibility_requirements, active
) VALUES
    (
        'FINV_PERSONAL', 'Personal Loan', 'PERSONAL',
        'Unsecured flexible financing for personal milestones, travel, or medical expenses.',
        50000.00, 2500000.00, 11.50, 25000.00, 6, 60,
        'Verified KYC, minimum ₹25,000 monthly income, steady employment or business income.', TRUE
    ),
    (
        'FINV_HOME', 'Home Loan', 'HOME',
        'Long-tenure residential housing finance with competitive reducing-balance interest.',
        500000.00, 10000000.00, 8.60, 45000.00, 24, 300,
        'Verified KYC, minimum ₹45,000 monthly income, valid income and address verification.', TRUE
    ),
    (
        'FINV_VEHICLE', 'Vehicle Loan', 'VEHICLE',
        'Fast-track financing for two-wheelers and four-wheelers.',
        100000.00, 3500000.00, 9.20, 30000.00, 12, 84,
        'Verified KYC, minimum ₹30,000 monthly income, employment stability proof.', TRUE
    ),
    (
        'FINV_EDUCATION', 'Education Loan', 'EDUCATION',
        'Structured academic financing for domestic and international higher studies.',
        100000.00, 5000000.00, 9.50, 20000.00, 12, 120,
        'Verified KYC, co-applicant or verifiable household income of ₹20,000+/month.', TRUE
    ),
    (
        'FINV_BUSINESS', 'Business Loan', 'BUSINESS',
        'Working capital and expansion financing for growing SMEs and self-employed professionals.',
        200000.00, 7500000.00, 12.20, 50000.00, 12, 84,
        'Verified KYC, minimum ₹50,000 monthly business cashflow, bank statement verification.', TRUE
    );

CREATE TABLE loan_applications (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    application_number VARCHAR(40) NOT NULL UNIQUE,
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE RESTRICT,
    loan_type_id UUID NOT NULL REFERENCES loan_types(id) ON DELETE RESTRICT,
    disbursement_account_id UUID REFERENCES bank_accounts(id) ON DELETE RESTRICT,
    requested_amount NUMERIC(19, 2) NOT NULL,
    tenure_months INT NOT NULL,
    agreed_interest_rate NUMERIC(6, 2) NOT NULL,
    agreed_loan_name VARCHAR(100) NOT NULL,
    purpose VARCHAR(255) NOT NULL,
    employment_type VARCHAR(40) NOT NULL,
    employer_name VARCHAR(150),
    employment_years INT NOT NULL,
    monthly_income NUMERIC(19, 2) NOT NULL,
    existing_monthly_obligations NUMERIC(19, 2) NOT NULL DEFAULT 0.00,
    simulated_credit_score INT NOT NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'PENDING',
    decision_reason VARCHAR(500),
    reviewed_by_user_id UUID REFERENCES users(id) ON DELETE SET NULL,
    reviewed_at TIMESTAMPTZ,
    approved_at TIMESTAMPTZ,
    disbursed_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_loan_app_status CHECK (status IN (
        'PENDING', 'DOCUMENTS_REQUIRED', 'VERIFIED', 'APPROVED', 'REJECTED', 'CANCELLED', 'DISBURSED', 'ACTIVE', 'CLOSED'
    )),
    CONSTRAINT chk_loan_app_amount CHECK (requested_amount > 0),
    CONSTRAINT chk_loan_app_tenure CHECK (tenure_months >= 3),
    CONSTRAINT chk_loan_app_income CHECK (monthly_income > 0),
    CONSTRAINT chk_loan_app_obligations CHECK (existing_monthly_obligations >= 0),
    CONSTRAINT chk_loan_app_credit_score CHECK (simulated_credit_score BETWEEN 300 AND 900),
    CONSTRAINT chk_loan_app_emp_years CHECK (employment_years >= 0)
);

CREATE INDEX idx_loan_applications_user_id ON loan_applications (user_id, created_at DESC);
CREATE INDEX idx_loan_applications_status ON loan_applications (status);

CREATE TABLE loan_documents (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    loan_application_id UUID NOT NULL REFERENCES loan_applications(id) ON DELETE CASCADE,
    uploaded_by_user_id UUID NOT NULL REFERENCES users(id) ON DELETE RESTRICT,
    document_type VARCHAR(50) NOT NULL,
    original_filename VARCHAR(255) NOT NULL,
    stored_filename VARCHAR(255) NOT NULL UNIQUE,
    content_type VARCHAR(100) NOT NULL,
    file_size_bytes BIGINT NOT NULL,
    verified BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_loan_doc_size CHECK (file_size_bytes > 0)
);

CREATE INDEX idx_loan_documents_app_id ON loan_documents (loan_application_id);

CREATE TABLE risk_assessments (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    loan_application_id UUID NOT NULL UNIQUE REFERENCES loan_applications(id) ON DELETE CASCADE,
    total_score INT NOT NULL,
    risk_category VARCHAR(20) NOT NULL,
    income_score INT NOT NULL,
    credit_score_points INT NOT NULL,
    employment_score INT NOT NULL,
    debt_ratio_score INT NOT NULL,
    repayment_history_score INT NOT NULL,
    debt_to_income_ratio NUMERIC(8, 4) NOT NULL,
    estimated_monthly_emi NUMERIC(19, 2) NOT NULL,
    existing_monthly_obligations NUMERIC(19, 2) NOT NULL,
    remaining_disposable_income NUMERIC(19, 2) NOT NULL,
    simulated_credit_score INT NOT NULL,
    indicative_eligible BOOLEAN NOT NULL,
    eligibility_recommendation VARCHAR(255) NOT NULL,
    contributing_factors TEXT NOT NULL,
    model_disclaimer VARCHAR(255) NOT NULL,
    assessed_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_risk_total_score CHECK (total_score BETWEEN 0 AND 100),
    CONSTRAINT chk_risk_category CHECK (risk_category IN ('LOW_RISK', 'MEDIUM_RISK', 'HIGH_RISK'))
);

CREATE TABLE loan_application_status_history (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    loan_application_id UUID NOT NULL REFERENCES loan_applications(id) ON DELETE CASCADE,
    from_status VARCHAR(30),
    to_status VARCHAR(30) NOT NULL,
    changed_by_user_id UUID REFERENCES users(id) ON DELETE SET NULL,
    changed_by_email VARCHAR(150),
    notes VARCHAR(500),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_loan_status_history_app_id ON loan_application_status_history (loan_application_id, created_at ASC);
