# Finova — Digital Banking & Loan Management System

**Tagline:** *Banking Smarter. Borrowing Better.*

Finova is a simulated digital banking, double-entry ledger, loan origination, credit risk assessment, and EMI management portfolio application built with **Java 21**, **Spring Boot 3.5**, **PostgreSQL 17**, **Flyway**, **React**, **Vite**, and **Tailwind CSS**.

> **Important Disclaimer:** Finova is a simulated demonstration platform using virtual money, fictional customer records, simulated credit scores, and sample KYC documents. It does not integrate with real banking networks or process real financial data.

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

## Database ER Diagram (Phase 1 Core Auth & Governance)

```mermaid
erDiagram
  users ||--o{ user_roles : has
  roles ||--o{ user_roles : assigned_to
  users ||--o{ refresh_tokens : owns
  users ||--o{ password_reset_tokens : requests
  users ||--o{ email_verification_tokens : verifies
  users ||--o{ audit_logs : actor
  users ||--o{ notifications : receives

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
  refresh_tokens {
    uuid id PK
    uuid user_id FK
    varchar token_hash UK
    boolean revoked
    timestamptz expires_at
  }
```

---

## Project Folder Structure

```text
Finova/
├── docker-compose.yml        # PostgreSQL 17 service + persistent volume finova_pgdata
├── .env.example              # Environment variable template (no real secrets)
├── .gitignore
├── README.md
├── PROJECT_PROGRESS.md
├── backend/
│   ├── mvnw / mvnw.cmd       # Maven Wrapper (no global Maven required)
│   ├── .mvn/wrapper/
│   ├── pom.xml
│   └── src/
│       ├── main/java/com/finova/
│       │   ├── admin/        # Admin user/staff management & overview APIs
│       │   ├── audit/        # Security & action audit logging
│       │   ├── auth/         # Register, login, refresh rotation, logout, password reset
│       │   ├── common/       # BaseEntity, ApiResponse, TokenUtils, PublicController
│       │   ├── config/       # OpenApiConfig, DemoDataSeeder
│       │   ├── exception/    # GlobalExceptionHandler & domain exceptions
│       │   ├── loan/         # Loan Officer overview & loan modules
│       │   ├── notification/ # In-app notifications & MailService adapters
│       │   ├── security/     # JWT, Spring Security, rate limiter, UserDetails
│       │   └── user/         # User entity, roles, profile service & endpoints
│       ├── main/resources/
│       │   ├── application.yml
│       │   ├── application-prod.yml
│       │   └── db/migration/V1__init_auth_schema.sql
│       └── test/java/com/finova/
└── frontend/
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
- `VITE_API_BASE_URL` (defaults to `http://localhost:8080/api`)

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

## Phase 1 API Endpoints

- `POST /api/auth/register` — Public customer registration (`CUSTOMER` role only)
- `POST /api/auth/login` — JWT access & refresh token issuance (with rate limiting & account lock)
- `POST /api/auth/refresh` — Refresh token rotation
- `POST /api/auth/logout` — Refresh token revocation & audit log
- `POST /api/auth/change-password` — Authenticated password update
- `POST /api/auth/forgot-password` / `POST /api/auth/reset-password`
- `POST /api/auth/verify-email`
- `GET /api/users/me`, `PUT /api/users/me` — Current user profile & preferences
- `GET /api/notifications`, `GET /api/notifications/unread-count`, `PATCH /api/notifications/{id}/read`, `PATCH /api/notifications/read-all`
- `GET /api/officer/overview` — Loan Officer / Admin access
- `GET /api/admin/overview`, `GET /api/admin/users`, `POST /api/admin/staff`, `PATCH /api/admin/users/{id}/status`, `GET /api/admin/audit-logs` — Admin access

---

## Known Limitations & Roadmap

Phase 1 delivers the foundational architecture, authentication, RBAC, PostgreSQL/Flyway setup, and frontend portals. Upcoming phases implement:
- **Phase 2:** Bank accounts (`SAVINGS`/`CURRENT`), beneficiaries, ACID row-locked transfers, double-entry ledger.
- **Phase 3:** KYC document upload/verification, loan products, loan applications, 100-point credit risk engine.
- **Phase 4:** Loan approval/disbursement, full backend EMI engine, amortization, auto-debit & overdue scheduler.
- **Phase 5:** OpenPDF statements/receipts/letters, analytics, fraud alerts, full audit coverage.
- **Phase 6–7:** Savings goals, fixed deposits, support tickets, Dockerfiles, and Render deployment configuration.
