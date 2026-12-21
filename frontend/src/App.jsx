import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom'
import { Toaster } from 'react-hot-toast'
import { AuthProvider } from './context/AuthContext'
import AiChatbotWidget from './components/AiChatbotWidget'
import ProtectedRoute from './components/ProtectedRoute'
import LandingPage from './pages/LandingPage'
import LoginPage from './pages/LoginPage'
import RegisterPage from './pages/RegisterPage'
import ForgotPasswordPage from './pages/ForgotPasswordPage'
import ResetPasswordPage from './pages/ResetPasswordPage'
import VerifyEmailPage from './pages/VerifyEmailPage'
import CustomerDashboard from './pages/CustomerDashboard'
import AccountsPage from './pages/AccountsPage'
import TransactionsPage from './pages/TransactionsPage'
import TransferPage from './pages/TransferPage'
import BeneficiariesPage from './pages/BeneficiariesPage'
import KycVerificationPage from './pages/KycVerificationPage'
import LoansPage from './pages/LoansPage'
import RepaymentsPage from './pages/RepaymentsPage'
import StatementsPage from './pages/StatementsPage'
import SupportPage from './pages/SupportPage'
import GoalsAndDepositsPage from './pages/GoalsAndDepositsPage'
import LoanOfficerDashboard from './pages/LoanOfficerDashboard'
import OfficerApplicationsPage from './pages/OfficerApplicationsPage'
import OfficerKycPage from './pages/OfficerKycPage'
import OfficerRiskPage from './pages/OfficerRiskPage'
import OfficerRepaymentsPage from './pages/OfficerRepaymentsPage'
import OfficerReportsPage from './pages/OfficerReportsPage'
import AdminDashboard from './pages/AdminDashboard'
import AdminAccountsPage from './pages/AdminAccountsPage'
import AdminTransactionsPage from './pages/AdminTransactionsPage'
import AdminLoanProductsPage from './pages/AdminLoanProductsPage'
import AdminApplicationsPage from './pages/AdminApplicationsPage'
import AdminFraudPage from './pages/AdminFraudPage'
import AdminReportsPage from './pages/AdminReportsPage'
import AdminSupportPage from './pages/AdminSupportPage'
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
                <AccountsPage />
              </ProtectedRoute>
            }
          />
          <Route
            path="/dashboard/transactions"
            element={
              <ProtectedRoute allowedRoles={['CUSTOMER']}>
                <TransactionsPage />
              </ProtectedRoute>
            }
          />
          <Route
            path="/dashboard/transfer"
            element={
              <ProtectedRoute allowedRoles={['CUSTOMER']}>
                <TransferPage />
              </ProtectedRoute>
            }
          />
          <Route
            path="/dashboard/beneficiaries"
            element={
              <ProtectedRoute allowedRoles={['CUSTOMER']}>
                <BeneficiariesPage />
              </ProtectedRoute>
            }
          />
          <Route
            path="/dashboard/loans"
            element={
              <ProtectedRoute allowedRoles={['CUSTOMER']}>
                <LoansPage />
              </ProtectedRoute>
            }
          />
          <Route
            path="/dashboard/repayments"
            element={
              <ProtectedRoute allowedRoles={['CUSTOMER']}>
                <RepaymentsPage />
              </ProtectedRoute>
            }
          />
          <Route
            path="/dashboard/statements"
            element={
              <ProtectedRoute allowedRoles={['CUSTOMER']}>
                <StatementsPage />
              </ProtectedRoute>
            }
          />
          <Route
            path="/dashboard/goals"
            element={
              <ProtectedRoute allowedRoles={['CUSTOMER']}>
                <GoalsAndDepositsPage />
              </ProtectedRoute>
            }
          />
          <Route
            path="/dashboard/kyc"
            element={
              <ProtectedRoute allowedRoles={['CUSTOMER']}>
                <KycVerificationPage />
              </ProtectedRoute>
            }
          />
          <Route
            path="/dashboard/support"
            element={
              <ProtectedRoute allowedRoles={['CUSTOMER']}>
                <SupportPage />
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
            path="/officer/applications"
            element={
              <ProtectedRoute allowedRoles={['LOAN_OFFICER', 'ADMIN']}>
                <OfficerApplicationsPage />
              </ProtectedRoute>
            }
          />
          <Route
            path="/officer/kyc"
            element={
              <ProtectedRoute allowedRoles={['LOAN_OFFICER', 'ADMIN']}>
                <OfficerKycPage />
              </ProtectedRoute>
            }
          />
          <Route
            path="/officer/risk"
            element={
              <ProtectedRoute allowedRoles={['LOAN_OFFICER', 'ADMIN']}>
                <OfficerRiskPage />
              </ProtectedRoute>
            }
          />
          <Route
            path="/officer/repayments"
            element={
              <ProtectedRoute allowedRoles={['LOAN_OFFICER', 'ADMIN']}>
                <OfficerRepaymentsPage />
              </ProtectedRoute>
            }
          />
          <Route
            path="/officer/reports"
            element={
              <ProtectedRoute allowedRoles={['LOAN_OFFICER', 'ADMIN']}>
                <OfficerReportsPage />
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
            path="/admin/accounts"
            element={
              <ProtectedRoute allowedRoles={['ADMIN']}>
                <AdminAccountsPage />
              </ProtectedRoute>
            }
          />
          <Route
            path="/admin/transactions"
            element={
              <ProtectedRoute allowedRoles={['ADMIN']}>
                <AdminTransactionsPage />
              </ProtectedRoute>
            }
          />
          <Route
            path="/admin/loan-products"
            element={
              <ProtectedRoute allowedRoles={['ADMIN']}>
                <AdminLoanProductsPage />
              </ProtectedRoute>
            }
          />
          <Route
            path="/admin/applications"
            element={
              <ProtectedRoute allowedRoles={['ADMIN']}>
                <AdminApplicationsPage />
              </ProtectedRoute>
            }
          />
          <Route
            path="/admin/fraud"
            element={
              <ProtectedRoute allowedRoles={['ADMIN']}>
                <AdminFraudPage />
              </ProtectedRoute>
            }
          />
          <Route
            path="/admin/reports"
            element={
              <ProtectedRoute allowedRoles={['ADMIN']}>
                <AdminReportsPage />
              </ProtectedRoute>
            }
          />
          <Route
            path="/admin/support"
            element={
              <ProtectedRoute allowedRoles={['ADMIN']}>
                <AdminSupportPage />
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
        <AiChatbotWidget />
      </BrowserRouter>
    </AuthProvider>
  )
}
