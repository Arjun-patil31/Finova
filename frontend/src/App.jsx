import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom'
import { Toaster } from 'react-hot-toast'
import { AuthProvider } from './context/AuthContext'
import ProtectedRoute from './components/ProtectedRoute'
import LandingPage from './pages/LandingPage'
import LoginPage from './pages/LoginPage'
import RegisterPage from './pages/RegisterPage'
import ForgotPasswordPage from './pages/ForgotPasswordPage'
import ResetPasswordPage from './pages/ResetPasswordPage'
import VerifyEmailPage from './pages/VerifyEmailPage'
import CustomerDashboard from './pages/CustomerDashboard'
import LoanOfficerDashboard from './pages/LoanOfficerDashboard'
import AdminDashboard from './pages/AdminDashboard'
import SettingsPage from './pages/SettingsPage'
import NotificationsPage from './pages/NotificationsPage'
import EmiCalculatorPage from './pages/EmiCalculatorPage'
import ModulePlaceholderPage from './pages/ModulePlaceholderPage'
import ForbiddenPage from './pages/ForbiddenPage'
import NotFoundPage from './pages/NotFoundPage'

export default function App() {
  return (
    <AuthProvider>
      <BrowserRouter>
        <Toaster position="top-right" toastOptions={{ duration: 4000 }} />
        <Routes>
          {/* Public */}
          <Route path="/" element={<LandingPage />} />
          <Route path="/login" element={<LoginPage />} />
          <Route path="/register" element={<RegisterPage />} />
          <Route path="/forgot-password" element={<ForgotPasswordPage />} />
          <Route path="/reset-password" element={<ResetPasswordPage />} />
          <Route path="/verify-email" element={<VerifyEmailPage />} />
          <Route path="/403" element={<ForbiddenPage />} />

          {/* Customer Portal */}
          <Route
            path="/dashboard"
            element={
              <ProtectedRoute allowedRoles={['CUSTOMER']}>
                <CustomerDashboard />
              </ProtectedRoute>
            }
          />
          <Route
            path="/dashboard/emi-calculator"
            element={
              <ProtectedRoute allowedRoles={['CUSTOMER']}>
                <EmiCalculatorPage />
              </ProtectedRoute>
            }
          />
          <Route
            path="/dashboard/notifications"
            element={
              <ProtectedRoute allowedRoles={['CUSTOMER']}>
                <NotificationsPage />
              </ProtectedRoute>
            }
          />
          <Route
            path="/dashboard/settings"
            element={
              <ProtectedRoute allowedRoles={['CUSTOMER']}>
                <SettingsPage />
              </ProtectedRoute>
            }
          />
          <Route
            path="/dashboard/accounts"
            element={
              <ProtectedRoute allowedRoles={['CUSTOMER']}>
                <ModulePlaceholderPage
                  title="My Bank Accounts"
                  phase="Phase 2 — Core Banking"
                  description="Savings and Current account opening, simulated IFSC generation, and demo deposits/withdrawals are slated for Phase 2."
                />
              </ProtectedRoute>
            }
          />
          <Route
            path="/dashboard/transactions"
            element={
              <ProtectedRoute allowedRoles={['CUSTOMER']}>
                <ModulePlaceholderPage
                  title="Transaction History"
                  phase="Phase 2 — Core Banking"
                  description="Double-entry ledger transactions, filtering, pagination, and OpenPDF transaction receipts are slated for Phase 2."
                />
              </ProtectedRoute>
            }
          />
          <Route
            path="/dashboard/transfer"
            element={
              <ProtectedRoute allowedRoles={['CUSTOMER']}>
                <ModulePlaceholderPage
                  title="Transfer Money"
                  phase="Phase 2 — Core Banking"
                  description="ACID row-locked account transfers with idempotency keys and daily transfer limit checks are slated for Phase 2."
                />
              </ProtectedRoute>
            }
          />
          <Route
            path="/dashboard/beneficiaries"
            element={
              <ProtectedRoute allowedRoles={['CUSTOMER']}>
                <ModulePlaceholderPage
                  title="Beneficiaries"
                  phase="Phase 2 — Core Banking"
                  description="Saved recipients, account validation, and quick transfers are slated for Phase 2."
                />
              </ProtectedRoute>
            }
          />
          <Route
            path="/dashboard/loans"
            element={
              <ProtectedRoute allowedRoles={['CUSTOMER']}>
                <ModulePlaceholderPage
                  title="Loans & Applications"
                  phase="Phase 3 & 4 — Loan Management"
                  description="Loan product browsing, eligibility assessment, and application tracking are slated for Phases 3 & 4."
                />
              </ProtectedRoute>
            }
          />
          <Route
            path="/dashboard/repayments"
            element={
              <ProtectedRoute allowedRoles={['CUSTOMER']}>
                <ModulePlaceholderPage
                  title="EMI Repayments"
                  phase="Phase 4 — EMI Engine"
                  description="Amortization schedules, manual & auto-debit EMI payments, and early closure are slated for Phase 4."
                />
              </ProtectedRoute>
            }
          />
          <Route
            path="/dashboard/statements"
            element={
              <ProtectedRoute allowedRoles={['CUSTOMER']}>
                <ModulePlaceholderPage
                  title="Account Statements"
                  phase="Phase 5 — PDF Reports"
                  description="OpenPDF bank statements, approval letters, and loan closure certificates are slated for Phase 5."
                />
              </ProtectedRoute>
            }
          />
          <Route
            path="/dashboard/kyc"
            element={
              <ProtectedRoute allowedRoles={['CUSTOMER']}>
                <ModulePlaceholderPage
                  title="KYC Verification"
                  phase="Phase 3 — KYC & Underwriting"
                  description="Fictional verification document uploads (PDF/JPG/PNG) and officer review status are slated for Phase 3."
                />
              </ProtectedRoute>
            }
          />
          <Route
            path="/dashboard/support"
            element={
              <ProtectedRoute allowedRoles={['CUSTOMER']}>
                <ModulePlaceholderPage
                  title="Customer Support"
                  phase="Phase 6 — Support Tickets"
                  description="Support ticket creation and tracking are slated for Phase 6."
                />
              </ProtectedRoute>
            }
          />

          {/* Loan Officer Portal */}
          <Route
            path="/officer"
            element={
              <ProtectedRoute allowedRoles={['LOAN_OFFICER', 'ADMIN']}>
                <LoanOfficerDashboard />
              </ProtectedRoute>
            }
          />
          <Route
            path="/officer/notifications"
            element={
              <ProtectedRoute allowedRoles={['LOAN_OFFICER', 'ADMIN']}>
                <NotificationsPage />
              </ProtectedRoute>
            }
          />
          <Route
            path="/officer/settings"
            element={
              <ProtectedRoute allowedRoles={['LOAN_OFFICER', 'ADMIN']}>
                <SettingsPage />
              </ProtectedRoute>
            }
          />
          <Route
            path="/officer/*"
            element={
              <ProtectedRoute allowedRoles={['LOAN_OFFICER', 'ADMIN']}>
                <ModulePlaceholderPage
                  title="Officer Underwriting Module"
                  phase="Phase 3 & 4 — Underwriting & EMI"
                  description="Loan application review, KYC document verification, risk scoring, and EMI monitoring will be enabled in Phases 3 & 4."
                />
              </ProtectedRoute>
            }
          />

          {/* Admin Portal */}
          <Route
            path="/admin"
            element={
              <ProtectedRoute allowedRoles={['ADMIN']}>
                <AdminDashboard />
              </ProtectedRoute>
            }
          />
          <Route
            path="/admin/users"
            element={
              <ProtectedRoute allowedRoles={['ADMIN']}>
                <AdminDashboard />
              </ProtectedRoute>
            }
          />
          <Route
            path="/admin/audit-logs"
            element={
              <ProtectedRoute allowedRoles={['ADMIN']}>
                <AdminDashboard />
              </ProtectedRoute>
            }
          />
          <Route
            path="/admin/settings"
            element={
              <ProtectedRoute allowedRoles={['ADMIN']}>
                <SettingsPage />
              </ProtectedRoute>
            }
          />
          <Route
            path="/admin/*"
            element={
              <ProtectedRoute allowedRoles={['ADMIN']}>
                <ModulePlaceholderPage
                  title="Administration Module"
                  phase="Phase 2–5 — Governance & Analytics"
                  description="Account freeze/unfreeze, loan product management, fraud monitoring, and summary PDF reports will be enabled in Phases 2–5."
                />
              </ProtectedRoute>
            }
          />

          <Route path="/404" element={<NotFoundPage />} />
          <Route path="*" element={<Navigate to="/404" replace />} />
        </Routes>
      </BrowserRouter>
    </AuthProvider>
  )
}
