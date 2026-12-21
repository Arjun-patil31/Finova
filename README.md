# Finova — Digital Banking & Loan Management System

**Tagline:** *Banking Smarter. Borrowing Better.*

Finova is a simulated digital banking, double-entry ledger, loan origination, credit risk assessment, and EMI management portfolio application built with **Java 21**, **Spring Boot 3.5**, **PostgreSQL 17**, **Flyway**, **React**, **Vite**, and **Tailwind CSS**.

> **Important Disclaimer:** Finova is a simulated demonstration platform using virtual money, fictional customer records, simulated credit scores, and sample KYC documents. It does not integrate with real banking networks or process real financial data.

---

## Problem Statement & Objectives

Modern digital banking requires strict financial data consistency, role-based access control, transparent loan underwriting, accurate reducing-balance amortization, and automated risk monitoring—features often fragmented or oversimplified in sample projects.

**Project Objectives:**
- Deliver an ACID-compliant, row-locked fund transfer and double-entry accounting ledger backed by PostgreSQL 17 and Flyway.
- Implement JWT authentication with refresh-token rotation, account lockout, rate limiting, and three-portal RBAC (`CUSTOMER`, `LOAN_OFFICER`, `ADMIN`).
- Provide end-to-end KYC verification, 100-point rule-based credit risk evaluation, loan disbursement, `BigDecimal` EMI amortization, overdue sweeps, and early closure.
- Generate 9 OpenPDF demonstration documents, CSV exports, rule-based fraud alerts, Spring AOP audit trails, support tickets, savings goals, fixed deposits, and virtual card controls.

---

## Technology Stack

- **Backend:** Java 21 LTS, Spring Boot 3.5.3, Spring MVC, Spring Security, JWT (`jjwt` 0.12.6), Spring Data JPA / Hibernate, Jakarta Bean Validation, Spring AOP, Spring Mail (with local dev adapter), OpenPDF, SpringDoc OpenAPI (Swagger UI), Maven Wrapper (`mvnw.cmd`).
- **Database:** PostgreSQL 17 (Docker Compose), Flyway migrations.
- **Frontend:** React 19, Vite 6, Tailwind CSS 3.4, React Router 7, Axios, Lucide React, Recharts, Framer Motion, React Hot Toast.

---

## System Architecture

```mermaid
flowchart LR
  User["Browser (React + Vite + Tailwind)"] -->|"REST API + Bearer JWT"| API["Spring Boot Controllers (/api/*)"]
  API --> Sec["Spring Security + JWT Filter + Rate Limiter"]
  Sec --> Svc["Service Layer (@Transactional, RBAC)"]
  Svc --> Repo["Spring Data JPA Repositories"]
  Repo --> PG[("PostgreSQL 17 + Flyway")]
  Svc --> Mail["Mail Adapter (Local Dev / SMTP)"]
  Svc --> Audit["Audit Logging Service"]
```

---

## Database ER Diagram (Phases 1–6)

```mermaid
erDiagram
  users ||--o{ user_roles : has
  roles ||--o{ user_roles : assigned_to
  users ||--o{ refresh_tokens : owns
  users ||--o{ password_reset_tokens : requests
  users ||--o{ email_verification_tokens : verifies
  users ||--o{ audit_logs : actor
  users ||--o{ notifications : receives
  users ||--o{ bank_accounts : owns
  users ||--o{ beneficiaries : saves
  users ||--o{ kyc_documents : submits
  users ||--o{ loan_applications : applies
  users ||--o{ loans : borrows
  users ||--o{ loan_payments : pays
  users ||--o{ fraud_alerts : flagged_in
  users ||--o{ support_tickets : submits
  users ||--o{ savings_goals : tracks
  users ||--o{ fixed_deposits : books
  users ||--o{ virtual_cards : controls
  bank_accounts ||--o| ledger_accounts : pairs_with
  bank_accounts ||--o| virtual_cards : secures
  bank_accounts ||--o{ transactions : source_or_dest
  transactions ||--o{ ledger_entries : records
  ledger_accounts ||--o{ ledger_entries : posts
  loan_types ||--o{ loan_applications : governs
  loan_applications ||--o{ loan_documents : attaches
  loan_applications ||--|| risk_assessments : scored_by
  loan_applications ||--o{ loan_application_status_history : tracks
  loan_applications ||--o| loans : disburses_into
  loans ||--o{ emi_schedules : generates
  loans ||--o{ loan_payments : records
  emi_schedules ||--o{ loan_payments : settles
  transactions ||--o{ loan_payments : backs
  transactions ||--o{ fraud_alerts : triggers

  users {
    uuid id PK
    varchar email UK
    varchar password_hash
    varchar kyc_status
    boolean email_verified
    boolean active
    int failed_login_attempts
    timestamptz locked_until
  }
  roles {
    bigint id PK
    varchar name UK
  }
  bank_accounts {
    uuid id PK
    uuid user_id FK
    varchar account_number UK
    varchar ifsc_code
    varchar account_type
    varchar status
    numeric balance
    varchar currency
    numeric daily_transfer_limit
  }
  ledger_accounts {
    uuid id PK
    uuid bank_account_id FK
    varchar ledger_code UK
    varchar ledger_type
    varchar currency
    numeric balance
  }
  beneficiaries {
    uuid id PK
    uuid owner_user_id FK
    varchar beneficiary_name
    varchar account_number
    varchar ifsc_code
  }
  transactions {
    uuid id PK
    varchar reference_number UK
    varchar idempotency_key
    varchar idempotency_payload_hash
    uuid source_account_id FK
    uuid destination_account_id FK
    varchar transaction_type
    varchar status
    numeric amount
    varchar currency
    timestamptz completed_at
  }
  ledger_entries {
    uuid id PK
    uuid transaction_id FK
    uuid ledger_account_id FK
    varchar entry_type
    numeric amount
    varchar currency
    numeric balance_after
  }
```

---

## Project Folder Structure

```text
Finova/
├── docker-compose.yml        # Full-stack PostgreSQL 17 + Backend + Frontend Compose
├── render.yaml               # Render Infrastructure-as-Code deployment blueprint
├── .env.example              # Environment variable template (no real secrets)
├── .gitignore
├── README.md
├── PROJECT_PROGRESS.md
├── backend/
│   ├── Dockerfile            # Multi-stage Java 21 / Maven Wrapper runtime image
│   ├── .dockerignore
│   ├── mvnw / mvnw.cmd       # Maven Wrapper (no global Maven required)
│   ├── .mvn/wrapper/
│   ├── pom.xml
│   └── src/
│       ├── main/java/com/finova/
│       │   ├── account/      # Bank accounts, IFSC/number generation, limits, status
│       │   ├── admin/        # Admin user/staff, account freeze/unfreeze, overview APIs
│       │   ├── audit/        # Security & action audit logging
│       │   ├── auth/         # Register, login, refresh rotation, logout, password reset
│       │   ├── beneficiary/  # Beneficiary validation, saved & recent recipients
│       │   ├── common/       # BaseEntity, ApiResponse, TokenUtils, PublicController
│       │   ├── config/       # OpenApiConfig, DemoDataSeeder
│       │   ├── emi/          # EMI calculator, amortization schedules, repayments, scheduler
│       │   ├── exception/    # GlobalExceptionHandler & domain exceptions
│       │   ├── fraud/        # Rule-based suspicious transaction & login alert detection
│       │   ├── kyc/          # KYC document upload, private storage, officer review
│       │   ├── ledger/       # Immutable double-entry ledger entities & read APIs
│       │   ├── loan/         # Loan products, applications, documents, officer workflow
│       │   ├── notification/ # In-app notifications & MailService adapters
│       │   ├── report/       # OpenPDF statements, receipts, letters, certificates & CSV export
│       │   ├── risk/         # 100-point rule-based credit risk & eligibility engine
│       │   ├── savings/      # Savings goals, simulated fixed deposits & virtual card controls
│       │   ├── security/     # JWT, Spring Security, rate limiter, UserDetails
│       │   ├── support/      # Customer support tickets & rule-based FAQ assistant
│       │   ├── transaction/  # Deposits, withdrawals, ACID transfers, idempotency
│       │   └── user/         # User entity, roles, profile service & endpoints
│       ├── main/resources/
│       │   ├── application.yml
│       │   ├── application-prod.yml
│       │   └── db/migration/
│       │       ├── V1__init_auth_schema.sql
│       │       ├── V2__init_banking_ledger_schema.sql
│       │       ├── V3__init_kyc_loans_risk_schema.sql
│       │       ├── V4__init_loans_emi_repayments_schema.sql
│       │       └── V5__init_fraud_support_goals_fd_schema.sql
│       └── test/java/com/finova/
└── frontend/
    ├── Dockerfile            # Multi-stage Node 22 + Nginx SPA image
    ├── .dockerignore
    ├── nginx.conf
    ├── package.json
    ├── vite.config.js
    ├── tailwind.config.js
    └── src/
        ├── components/       # BrandLogo, DashboardLayout, EmiCalculatorWidget, ProtectedRoute
        ├── context/          # AuthContext (JWT, role routing, dark mode)
        ├── lib/              # Axios client with auto token refresh
        └── pages/            # Landing, Login, Register, Dashboards, Settings, Notifications
```

---

## Prerequisites

- **Java 21 LTS** (`JAVA_HOME` configured)
- **Node.js LTS & npm**
- **Docker Desktop** (running)
- **Git**

Global Maven and native PostgreSQL installations are **not** required.

---

## Environment Variables

Copy `.env.example` to `.env` and fill in local values:

```powershell
Copy-Item .env.example .env
```

Key variables:
- `DB_NAME`, `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`
- `JWT_SECRET` (minimum 32 bytes / 256 bits)
- `JWT_ACCESS_EXPIRATION_MS`, `JWT_REFRESH_EXPIRATION_MS`
- `PORT` (defaults to `8080`)
- `FRONTEND_URL` (defaults to `http://localhost:5173`)
- `MAIL_ENABLED`, `MAIL_HOST`, `MAIL_PORT`, `MAIL_USERNAME`, `MAIL_PASSWORD`, `MAIL_FROM`
- `FILE_STORAGE_PATH`
- `DEMO_SEED_ENABLED` (`true` for local dev only; `false` in production)
- `BOOTSTRAP_ADMIN_EMAIL`, `BOOTSTRAP_ADMIN_PASSWORD`, `BOOTSTRAP_OFFICER1_EMAIL`, `BOOTSTRAP_OFFICER1_PASSWORD`, `BOOTSTRAP_OFFICER2_EMAIL`, `BOOTSTRAP_OFFICER2_PASSWORD` (optional production Admin & Loan Officer bootstrap credentials; skipped when blank)
- `VITE_API_BASE_URL` (defaults to `/api` in unified production builds or `http://localhost:8080/api` locally)

---

## Local Setup & Startup (Windows PowerShell)

### 1. Start PostgreSQL 17 via Docker Compose

```powershell
docker-compose up -d
docker ps --filter "name=finova-postgres"
```

### 2. Load `.env` and Start the Spring Boot Backend

```powershell
Get-Content .env | Where-Object { $_ -and $_ -notmatch '^\s*#' } | ForEach-Object {
    $parts = $_ -split '=', 2
    if ($parts.Length -eq 2) {
        [Environment]::SetEnvironmentVariable($parts[0].Trim(), $parts[1].Trim(), 'Process')
    }
}
Set-Location backend
.\mvnw.cmd spring-boot:run
```

- Backend API: `http://localhost:8080`
- Swagger UI: `http://localhost:8080/swagger-ui.html`
- Health Check: `http://localhost:8080/actuator/health`

### 3. Start the React Frontend

In a second PowerShell window:

```powershell
Set-Location frontend
npm install
npm run dev
```

- Frontend App: `http://localhost:5173`

---

## Demo Login Credentials (Local Development Only)

When `DEMO_SEED_ENABLED=true`, `DemoDataSeeder` creates:

| Role | Email | Password |
| :--- | :--- | :--- |
| **ADMIN** | `admin@finova.local` | `FinovaAdmin@2026!` |
| **LOAN_OFFICER** | `officer1@finova.local` | `FinovaOfficer@2026!` |
| **LOAN_OFFICER** | `officer2@finova.local` | `FinovaOfficer@2026!` |
| **CUSTOMER** | `aarav.sharma@finova.local` | `FinovaUser@2026!` |
| **CUSTOMER** | `priya.nair@finova.local` | `FinovaUser@2026!` |
| **CUSTOMER** | `kabir.verma@finova.local` | `FinovaUser@2026!` |

> **Warning:** Demo seeding is disabled in `application-prod.yml` and must remain disabled in public deployments.

---

## Running Tests & Production Build

```powershell
# Backend unit + PostgreSQL integration tests (with .env loaded)
Set-Location backend
.\mvnw.cmd test

# Frontend production build
Set-Location frontend
npm run build
```

---

## API Endpoints (Phases 1–6)

### Phase 1 — Auth, Users, Notifications & Admin
- `POST /api/auth/register`, `/login`, `/refresh`, `/logout`, `/change-password`, `/forgot-password`, `/reset-password`, `/verify-email`
- `GET /api/users/me`, `PUT /api/users/me`
- `GET /api/notifications`, `/unread-count`, `PATCH /api/notifications/{id}/read`, `/read-all`
- `GET /api/officer/overview`
- `GET /api/admin/overview`, `/users`, `POST /api/admin/staff`, `PATCH /api/admin/users/{id}/status`, `GET /api/admin/audit-logs`

### Phase 2 — Bank Accounts, Transactions, Ledger & Beneficiaries
- `POST /api/accounts`, `GET /api/accounts/me`, `GET /api/accounts/{id}`, `POST /api/accounts/{id}/deposit`, `POST /api/accounts/{id}/withdraw`, `GET /api/accounts/lookup`, `PATCH /api/accounts/{id}/limit`, `POST /api/accounts/{id}/activate`, `POST /api/accounts/{id}/close`
- `POST /api/transactions/transfer`, `GET /api/transactions/me`, `GET /api/transactions/{id}` (supports `Idempotency-Key` with payload-mismatch rejection)
- `GET /api/dashboard/customer`, `GET /api/dashboard/customer/analytics`
- `GET /api/ledger/accounts/{accountId}`, `GET /api/ledger/transactions/{transactionId}` (read-only double-entry ledger)
- `POST /api/beneficiaries`, `GET /api/beneficiaries`, `GET /api/beneficiaries/recent`, `DELETE /api/beneficiaries/{id}`
- `GET /api/admin/accounts`, `POST /api/admin/accounts/{id}/freeze`, `POST /api/admin/accounts/{id}/unfreeze`, `POST /api/admin/accounts/{id}/close`, `GET /api/admin/transactions`

### Phase 3 — KYC Verification, Loan Products, Applications & Credit Risk
- `POST /api/kyc/documents`, `GET /api/kyc/documents/me`, `GET /api/kyc/documents/{id}/file`
- `GET /api/officer/kyc`, `POST /api/officer/kyc/{id}/verify`, `POST /api/officer/kyc/{id}/reject`
- `GET /api/public/loan-products`, `GET /api/loans/products`, `POST /api/loans/eligibility-check`
- `POST /api/loans/applications`, `GET /api/loans/applications/me`, `GET /api/loans/applications/{id}`, `POST /api/loans/applications/{id}/documents`, `GET /api/loans/documents/{id}/file`, `POST /api/loans/applications/{id}/cancel`
- `GET /api/officer/overview`, `GET /api/officer/applications`, `GET /api/officer/applications/{id}`, `POST /api/officer/applications/{id}/verify`, `/request-documents`, `/recalculate-risk`, `/approve`, `/reject`
- `GET /api/admin/loan-products`, `POST /api/admin/loan-products`, `PUT /api/admin/loan-products/{id}`, `PATCH /api/admin/loan-products/{id}/status`, `GET /api/admin/applications`

### Phase 4 — Loan Disbursement, Active Loans, EMI Engine & Repayments
- `POST /api/emi/calculate` (fixed-rate reducing-balance & 0% interest amortization schedule)
- `GET /api/emi/loans/me`, `GET /api/emi/loans/{loanId}`, `GET /api/emi/loans/{loanId}/schedule`, `GET /api/emi/loans/{loanId}/payments`, `GET /api/emi/payments/me`
- `POST /api/emi/loans/{loanId}/pay` (idempotent, row-locked EMI payment + double-entry ledger)
- `PATCH /api/emi/loans/{loanId}/auto-debit` (automatic EMI consent toggle & repayment account)
- `GET /api/emi/loans/{loanId}/early-closure-quote`, `POST /api/emi/loans/{loanId}/early-close`
- `POST /api/officer/applications/{id}/disburse`, `GET /api/officer/loans`, `GET /api/officer/loans/{id}/schedule`, `GET /api/officer/overdue-emis`, `POST /api/officer/emi/run-sweep`

### Phase 5 & 6 — OpenPDF Reports, CSV Export, Fraud Alerts, Support, Goals, FDs & Virtual Cards
- `GET /api/reports/accounts/{id}/statement`, `/transactions/statement`, `/transactions/csv`, `/transactions/{id}/receipt`, `/loans/applications/{id}/approval-letter`, `/loans/applications/{id}/risk-assessment`, `/loans/{id}/schedule`, `/loans/{id}/repayment-statement`, `/loans/{id}/closure-certificate`, `/admin/summary`
- `GET /api/fraud/alerts`, `PATCH /api/fraud/alerts/{id}/resolve`
- `POST /api/support/tickets`, `GET /api/support/tickets/me`, `POST /api/support/faq`, `GET /api/admin/support/tickets`, `PATCH /api/admin/support/tickets/{id}`
- `POST /api/goals`, `GET /api/goals/me`, `POST /api/goals/{id}/contribute`, `POST /api/goals/{id}/redeem`
- `POST /api/fixed-deposits`, `GET /api/fixed-deposits/me`, `POST /api/fixed-deposits/{id}/liquidate`
- `POST /api/cards/issue`, `GET /api/cards/me`, `PATCH /api/cards/{id}/controls`

---

## Known Limitations & Roadmap

All 7 implementation phases are complete.

### Known Limitations (Demonstration Scope)
- All accounts, IFSC codes, credit scores, KYC documents, debit card controls, and INR funds are **simulated** (no external payment rail, UPI, NEFT, or real credit bureau APIs).
- Local document storage (`FILE_STORAGE_PATH`) writes to disk; in cloud environments without a persistent disk volume (such as ephemeral containers), uploaded sample files do not survive container restarts unless backed by a Render Persistent Disk or object storage (e.g., S3).
- Fraud alerts and credit risk scores are deterministic rule-based demonstration models.

### Future Enhancements
- Object storage adapter (Amazon S3 / Cloudflare R2) for uploaded KYC and loan documents.
- WebSocket push notifications alongside database polling.
- Scheduled fixed-deposit maturity auto-payout job and multi-currency FX wallet support.

---

## Full-Stack Docker Deployment

Ensure `.env` exists (copied from `.env.example` with strong local credentials):

```powershell
docker-compose up -d --build
```

- **PostgreSQL 17:** `127.0.0.1:5432` (persisted via `finova_pgdata` volume)
- **Spring Boot Backend:** `http://localhost:8080` (`GET /actuator/health`)
- **React Frontend (Nginx):** `http://localhost:5173`

For local development with backend/frontend outside Docker, start only PostgreSQL:

```powershell
docker-compose up -d postgres
```

---

## Unified Single-URL Cloud Deployment Guide (Render)

Finova includes a unified root [`Dockerfile`](Dockerfile) and [`render.yaml`](render.yaml) blueprint that bundle the built React UI (`VITE_API_BASE_URL=/api`) directly inside the Spring Boot application so one live URL serves both the web UI and `/api/**`:

1. **Managed PostgreSQL 17 (`finova-db`):** Provisioned automatically via [`render.yaml`](render.yaml) on Render Blueprint deploy (`finova_db`).
2. **Unified Web App (`finova-app`, Docker):**
   - Root Context `.` using `./Dockerfile` (`docker-entrypoint.sh` automatically converts Render's `DATABASE_URL` into `DB_URL`, `DB_USERNAME`, and `DB_PASSWORD`, and respects `PORT`).
   - Serves the React SPA (`/` and client routes via `SpaForwardingController`) + REST API (`/api/**`) from the **single Render URL** with zero cross-origin issues.
   - Runs with `SPRING_PROFILES_ACTIVE=prod` and `DEMO_SEED_ENABLED=false` (never expose demo admin credentials in public deployments).
   - **Optional Staff Bootstrap (1 Admin + 2 Loan Officers):** Set `BOOTSTRAP_ADMIN_EMAIL`, `BOOTSTRAP_ADMIN_PASSWORD` (and optionally `BOOTSTRAP_OFFICER1_EMAIL/PASSWORD`, `BOOTSTRAP_OFFICER2_EMAIL/PASSWORD`) in the Render Environment tab if you want staff accounts created automatically on startup. Leave blank to skip.
   - Note: Render's `free` tier uses an ephemeral container filesystem—uploaded sample KYC documents will not persist across restarts unless you upgrade to `starter` and attach a Persistent Disk at `/var/finova/storage` (matching `FILE_STORAGE_PATH=/var/finova/storage`).
   - Health Check Path: `/actuator/health`.

## UI Enhancements

- **Finova AI Assistant:** Floating bottom-right assistant (`AiChatbotWidget` -> `POST /api/public/assistant`) providing guided answers, follow-up chips, and quick navigation links across banking & loan topics without accessing private customer data.
- **4-Theme Palette Switcher:** Switch dynamically between **Navy Emerald**, **Ocean Sapphire**, **Royal Violet**, and **Warm Gold** (`ColorThemePicker` in the header and Settings page, persisted per browser alongside Light/Dark mode).
