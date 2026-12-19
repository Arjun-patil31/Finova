# Finova — Project Progress

## Completed Modules (Phase 1)

1. **Environment & Database Infrastructure**
   - Docker Compose configuration for PostgreSQL 17 (`finova_db`) with persistent `finova_pgdata` volume bound to `127.0.0.1:5432`.
   - `.env.example`, local `.env` (excluded from Git), and `.gitignore`.
2. **Backend Core & Security (`com.finova`)**
   - Java 21 + Spring Boot 3.5.3 + Maven Wrapper (`mvnw.cmd`).
   - Flyway migration `V1__init_auth_schema.sql` creating `roles`, `users`, `user_roles`, `refresh_tokens`, `password_reset_tokens`, `email_verification_tokens`, `audit_logs`, and `notifications`.
   - Spring Security stateless JWT authentication (`JwtService`, `JwtAuthenticationFilter`), BCrypt password hashing (strength 12), login rate limiting (`LoginRateLimiter`), and account locking after 5 failed attempts.
   - Public registration restricted strictly to `CUSTOMER`, with admin-only staff creation (`LOAN_OFFICER`, `ADMIN`) via `/api/admin/staff`.
   - Refresh token rotation with reuse detection and logout revocation.
   - Audit logging (`AuditService`), in-app notifications (`NotificationService`), and local/SMTP mail adapters (`LocalMailService`, `SmtpMailService`).
   - Global exception handling (`GlobalExceptionHandler`) and OpenAPI/Swagger UI (`/swagger-ui.html`).
   - Dev-only demo user seeding (`DemoDataSeeder`).
3. **Frontend Application (`frontend/`)**
   - React 19 + Vite + Tailwind CSS + React Router + Axios (automatic token refresh) + Recharts + Framer Motion + React Hot Toast.
   - Public Landing Page with hero, banking features, loan products, interactive EMI calculator (`EmiCalculatorWidget`), security overview, how-it-works, FAQ, and footer.
   - Auth pages: Login (with dev demo account quick-fill), Register (with live password policy checklist), Forgot Password, Reset Password, Verify Email.
   - Role-protected dashboards & sidebars for Customer (`/dashboard`), Loan Officer (`/officer`), and Admin (`/admin`), plus Settings, Notifications, 403, and 404 pages.

## Pending Modules (Phases 2–7)

- **Phase 2:** Bank accounts (`SAVINGS`, `CURRENT`), beneficiaries, internal transfers, double-entry ledger, pessimistic row locking, idempotency keys.
- **Phase 3:** KYC document upload & verification, loan types & applications, rule-based credit risk engine, loan officer review queues.
- **Phase 4:** Loan approval, atomic disbursement, backend EMI schedule & repayment engine, overdue/auto-debit Spring Scheduler.
- **Phase 5:** OpenPDF reports, customer & admin financial analytics, rule-based fraud detection alerts, Spring AOP audit coverage.
- **Phase 6:** Savings goals, fixed deposits, support tickets, CSV export, expanded integration & concurrency tests.
- **Phase 7:** Backend & frontend Dockerfiles, production Render deployment config, end-to-end QA.

## Test & Build Results (Phase 1)

- **Backend (`.\mvnw.cmd test` against PostgreSQL 17):** 6 tests run, 0 failures, 0 errors (`FinovaApplicationTests`, `AuthServiceUnitTest`, `AuthSecurityIntegrationTest`).
- **Frontend (`npm run build`):** Verified clean Vite production build.

## Known Issues

- Sidebar links for Phase 2–6 modules currently route to informative phase placeholder views until their respective backend modules are implemented.

## Next Development Steps

1. Start Phase 2: Create `V2__init_banking_ledger_schema.sql` (`bank_accounts`, `beneficiaries`, `transactions`, `ledger_entries`).
2. Implement `account`, `beneficiary`, `transaction`, and `ledger` backend modules with `@Transactional`, row-level locking (`PESSIMISTIC_WRITE`), and idempotency keys.
3. Build Customer Accounts, Transfer Money, Beneficiaries, and Transaction History UI pages.
