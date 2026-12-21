import { useEffect, useState } from 'react'
import { Link, useLocation, useNavigate } from 'react-router-dom'
import {
  Activity,
  ArrowLeftRight,
  BadgeCheck,
  Bell,
  Briefcase,
  Calculator,
  CalendarClock,
  CreditCard,
  FileBarChart,
  FileCheck2,
  FileSpreadsheet,
  HelpCircle,
  LayoutDashboard,
  Landmark,
  LogOut,
  Menu,
  Moon,
  PiggyBank,
  Search,
  Settings,
  ShieldAlert,
  ShieldCheck,
  Sun,
  Users,
  Wallet,
  X,
} from 'lucide-react'
import BrandLogo from './BrandLogo'
import ColorThemePicker from './ColorThemePicker'
import { getPrimaryRole, useAuth } from '../context/AuthContext'
import api from '../lib/api'

const CUSTOMER_NAV = [
  { label: 'Overview', to: '/dashboard', icon: LayoutDashboard },
  { label: 'My Accounts', to: '/dashboard/accounts', icon: Wallet },
  { label: 'Transactions', to: '/dashboard/transactions', icon: ArrowLeftRight },
  { label: 'Transfer Money', to: '/dashboard/transfer', icon: CreditCard },
  { label: 'Beneficiaries', to: '/dashboard/beneficiaries', icon: Users },
  { label: 'Loans', to: '/dashboard/loans', icon: Landmark },
  { label: 'EMI Calculator', to: '/dashboard/emi-calculator', icon: Calculator },
  { label: 'Repayments', to: '/dashboard/repayments', icon: CalendarClock },
  { label: 'Statements', to: '/dashboard/statements', icon: FileSpreadsheet },
  { label: 'Savings & Cards', to: '/dashboard/goals', icon: PiggyBank },
  { label: 'KYC Verification', to: '/dashboard/kyc', icon: BadgeCheck },
  { label: 'Notifications', to: '/dashboard/notifications', icon: Bell },
  { label: 'Support', to: '/dashboard/support', icon: HelpCircle },
  { label: 'Settings', to: '/dashboard/settings', icon: Settings },
]

const OFFICER_NAV = [
  { label: 'Dashboard', to: '/officer', icon: LayoutDashboard },
  { label: 'Loan Applications', to: '/officer/applications', icon: Briefcase },
  { label: 'KYC Reviews', to: '/officer/kyc', icon: FileCheck2 },
  { label: 'Risk Assessment', to: '/officer/risk', icon: Activity },
  { label: 'Repayments & EMIs', to: '/officer/repayments', icon: CalendarClock },
  { label: 'Assessment Reports', to: '/officer/reports', icon: FileBarChart },
  { label: 'Notifications', to: '/officer/notifications', icon: Bell },
  { label: 'Settings', to: '/officer/settings', icon: Settings },
]

const ADMIN_NAV = [
  { label: 'Overview', to: '/admin', icon: LayoutDashboard },
  { label: 'Users & Officers', to: '/admin/users', icon: Users },
  { label: 'Bank Accounts', to: '/admin/accounts', icon: Wallet },
  { label: 'Transactions', to: '/admin/transactions', icon: ArrowLeftRight },
  { label: 'Loan Products', to: '/admin/loan-products', icon: Landmark },
  { label: 'Loan Applications', to: '/admin/applications', icon: Briefcase },
  { label: 'Fraud Alerts', to: '/admin/fraud', icon: ShieldAlert },
  { label: 'Audit Logs', to: '/admin/audit-logs', icon: ShieldCheck },
  { label: 'Reports', to: '/admin/reports', icon: FileBarChart },
  { label: 'Support Tickets', to: '/admin/support', icon: HelpCircle },
  { label: 'Settings', to: '/admin/settings', icon: Settings },
]

export default function DashboardLayout({ title, subtitle, children }) {
  const { user, logout, darkMode, toggleDarkMode } = useAuth()
  const location = useLocation()
  const navigate = useNavigate()
  const [sidebarOpen, setSidebarOpen] = useState(false)
  const [unreadCount, setUnreadCount] = useState(0)

  const role = getPrimaryRole(user)
  const navItems = role === 'ADMIN' ? ADMIN_NAV : role === 'LOAN_OFFICER' ? OFFICER_NAV : CUSTOMER_NAV
  const isOfficerTheme = role === 'LOAN_OFFICER'

  useEffect(() => {
    let active = true
    const fetchUnread = async () => {
      try {
        const res = await api.get('/notifications/unread-count')
        if (active) setUnreadCount(res.data?.data?.unreadCount || 0)
      } catch {
        // Ignore transient polling failures
      }
    }
    fetchUnread()
    const timer = setInterval(fetchUnread, 30000)
    return () => {
      active = false
      clearInterval(timer)
    }
  }, [location.pathname])

  const handleLogout = async () => {
    await logout()
    navigate('/login')
  }

  const notificationsPath =
    role === 'ADMIN' ? '/admin/audit-logs' : role === 'LOAN_OFFICER' ? '/officer/notifications' : '/dashboard/notifications'

  return (
    <div className="min-h-screen flex bg-slate-50 dark:bg-slate-950">
      {/* Mobile Overlay */}
      {sidebarOpen && (
        <div
          className="fixed inset-0 z-40 bg-slate-900/50 backdrop-blur-sm lg:hidden"
          onClick={() => setSidebarOpen(false)}
        />
      )}

      {/* Sidebar */}
      <aside
        className={`fixed inset-y-0 left-0 z-50 w-64 transform transition-transform duration-200 lg:static lg:translate-x-0 flex flex-col ${
          sidebarOpen ? 'translate-x-0' : '-translate-x-full'
        } ${
          isOfficerTheme
            ? 'bg-navy-900 text-slate-100 border-r border-navy-800'
            : 'bg-white dark:bg-slate-900 border-r border-slate-200 dark:border-slate-800 text-slate-800 dark:text-slate-100'
        }`}
      >
        <div className="h-16 px-5 flex items-center justify-between border-b border-slate-200/70 dark:border-slate-800">
          <Link to="/">
            <BrandLogo darkText={!isOfficerTheme} />
          </Link>
          <button
            type="button"
            onClick={() => setSidebarOpen(false)}
            className="lg:hidden p-1.5 rounded-lg hover:bg-slate-100 dark:hover:bg-slate-800"
          >
            <X className="w-5 h-5" />
          </button>
        </div>

        <div className="px-4 py-3">
          <span
            className={`inline-flex items-center gap-1.5 px-2.5 py-1 rounded-full text-[11px] font-semibold tracking-wide uppercase ${
              role === 'ADMIN'
                ? 'bg-amber-500/15 text-amber-600 dark:text-amber-400'
                : role === 'LOAN_OFFICER'
                ? 'bg-emerald-500/20 text-emerald-300'
                : 'bg-emerald-500/10 text-emerald-600 dark:text-emerald-400'
            }`}
          >
            {role.replace('_', ' ')} PORTAL
          </span>
        </div>

        <nav className="flex-1 overflow-y-auto px-3 pb-4 space-y-1">
          {navItems.map((item) => {
            const Icon = item.icon
            const isActive = location.pathname === item.to
            return (
              <Link
                key={item.to}
                to={item.to}
                onClick={() => setSidebarOpen(false)}
                className={`flex items-center gap-3 px-3.5 py-2.5 rounded-xl text-sm font-medium transition ${
                  isActive
                    ? isOfficerTheme
                      ? 'bg-emerald-500/20 text-emerald-300'
                      : 'bg-navy-900 text-white dark:bg-emerald-500 dark:text-navy-950 shadow-sm'
                    : isOfficerTheme
                    ? 'text-slate-300 hover:bg-navy-800 hover:text-white'
                    : 'text-slate-600 dark:text-slate-400 hover:bg-slate-100 dark:hover:bg-slate-800/70 hover:text-navy-900 dark:hover:text-white'
                }`}
              >
                <Icon className="w-4 h-4 shrink-0" />
                <span>{item.label}</span>
              </Link>
            )
          })}
        </nav>

        <div className="p-3 border-t border-slate-200/70 dark:border-slate-800 space-y-2">
          <button
            type="button"
            onClick={handleLogout}
            className={`w-full flex items-center gap-3 px-3.5 py-2.5 rounded-xl text-sm font-medium transition ${
              isOfficerTheme
                ? 'text-rose-300 hover:bg-rose-500/15'
                : 'text-rose-600 dark:text-rose-400 hover:bg-rose-50 dark:hover:bg-rose-950/30'
            }`}
          >
            <LogOut className="w-4 h-4" />
            <span>Logout</span>
          </button>
        </div>
      </aside>

      {/* Main Content */}
      <div className="flex-1 flex flex-col min-w-0">
        {/* Top Header */}
        <header className="h-16 bg-white dark:bg-slate-900 border-b border-slate-200 dark:border-slate-800 px-4 sm:px-6 flex items-center justify-between gap-4 sticky top-0 z-30">
          <div className="flex items-center gap-3 min-w-0">
            <button
              type="button"
              onClick={() => setSidebarOpen(true)}
              className="lg:hidden p-2 rounded-xl border border-slate-200 dark:border-slate-700 text-slate-600 dark:text-slate-300"
            >
              <Menu className="w-5 h-5" />
            </button>
            <div className="truncate">
              <h1 className="text-lg sm:text-xl font-bold text-navy-900 dark:text-white truncate">{title}</h1>
              {subtitle && (
                <p className="text-xs text-slate-500 dark:text-slate-400 hidden sm:block truncate">{subtitle}</p>
              )}
            </div>
          </div>

          <div className="flex items-center gap-2.5 sm:gap-3">
            <div className="hidden md:flex items-center gap-2 px-3 py-1.5 rounded-xl bg-slate-100 dark:bg-slate-800 border border-slate-200/60 dark:border-slate-700 w-56">
              <Search className="w-4 h-4 text-slate-400" />
              <input
                type="text"
                placeholder="Search Finova..."
                className="bg-transparent text-sm outline-none w-full text-slate-700 dark:text-slate-200 placeholder:text-slate-400"
              />
            </div>

            <ColorThemePicker variant="compact" surface="light" />
            <button
              type="button"
              onClick={toggleDarkMode}
              title="Toggle Dark Mode"
              className="p-2 rounded-xl border border-slate-200 dark:border-slate-700 text-slate-600 dark:text-slate-300 hover:bg-slate-100 dark:hover:bg-slate-800 transition"
            >
              {darkMode ? <Sun className="w-4 h-4" /> : <Moon className="w-4 h-4" />}
            </button>

            <Link
              to={notificationsPath}
              className="relative p-2 rounded-xl border border-slate-200 dark:border-slate-700 text-slate-600 dark:text-slate-300 hover:bg-slate-100 dark:hover:bg-slate-800 transition"
            >
              <Bell className="w-4 h-4" />
              {unreadCount > 0 && (
                <span className="absolute -top-1 -right-1 min-w-[18px] h-[18px] px-1 rounded-full bg-emerald-500 text-white text-[10px] font-bold flex items-center justify-center">
                  {unreadCount > 9 ? '9+' : unreadCount}
                </span>
              )}
            </Link>

            <div className="flex items-center gap-2.5 pl-2 border-l border-slate-200 dark:border-slate-800">
              <div className="h-9 w-9 rounded-full bg-navy-900 dark:bg-emerald-500 text-white dark:text-navy-950 font-bold text-xs flex items-center justify-center">
                {user?.firstName?.[0]}
                {user?.lastName?.[0]}
              </div>
              <div className="hidden sm:block text-left leading-tight">
                <p className="text-xs font-semibold text-navy-900 dark:text-white">{user?.fullName}</p>
                <p className="text-[11px] text-slate-500 dark:text-slate-400 truncate max-w-[130px]">{user?.email}</p>
              </div>
            </div>
          </div>
        </header>

        {/* Simulated Environment Banner */}
        <div className="bg-navy-900/5 dark:bg-emerald-500/10 border-b border-slate-200/70 dark:border-slate-800 px-4 sm:px-6 py-1.5 text-[11px] text-slate-600 dark:text-slate-300 flex items-center justify-between">
          <span>
            Simulated Banking Environment: Virtual balances, sample KYC records, and demonstration credit metrics only.
          </span>
          <span className="hidden sm:inline font-medium text-emerald-600 dark:text-emerald-400">
            KYC: {user?.kycStatus || 'NOT_SUBMITTED'}
          </span>
        </div>

        {/* Page Body */}
        <main className="flex-1 p-4 sm:p-6 max-w-7xl w-full mx-auto">{children}</main>
      </div>
    </div>
  )
}
