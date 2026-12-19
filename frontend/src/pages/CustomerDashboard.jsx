import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import toast from 'react-hot-toast'
import {
  ArrowDownLeft,
  ArrowLeftRight,
  ArrowUpRight,
  BadgeCheck,
  Bell,
  Calculator,
  CalendarClock,
  CreditCard,
  FileSpreadsheet,
  Landmark,
  PlusCircle,
  Send,
  TrendingDown,
  TrendingUp,
  Users,
  Wallet,
} from 'lucide-react'
import {
  Bar,
  BarChart,
  CartesianGrid,
  Cell,
  Pie,
  PieChart,
  ResponsiveContainer,
  Tooltip,
  XAxis,
  YAxis,
} from 'recharts'
import DashboardLayout from '../components/DashboardLayout'
import { useAuth } from '../context/AuthContext'
import api, { extractErrorMessage } from '../lib/api'

const QUICK_ACTIONS = [
  { label: 'Transfer Money', to: '/dashboard/transfer', icon: Send, tone: 'bg-navy-900 text-white' },
  { label: 'Add Demo Funds', to: '/dashboard/accounts', icon: PlusCircle, tone: 'bg-emerald-500 text-navy-950' },
  { label: 'Apply for Loan', to: '/dashboard/loans', icon: Landmark, tone: 'bg-slate-100 dark:bg-slate-800 text-navy-900 dark:text-white' },
  { label: 'Calculate EMI', to: '/dashboard/emi-calculator', icon: Calculator, tone: 'bg-slate-100 dark:bg-slate-800 text-navy-900 dark:text-white' },
  { label: 'Statements', to: '/dashboard/statements', icon: FileSpreadsheet, tone: 'bg-slate-100 dark:bg-slate-800 text-navy-900 dark:text-white' },
  { label: 'Beneficiaries', to: '/dashboard/beneficiaries', icon: Users, tone: 'bg-slate-100 dark:bg-slate-800 text-navy-900 dark:text-white' },
  { label: 'Pay EMI', to: '/dashboard/repayments', icon: CalendarClock, tone: 'bg-slate-100 dark:bg-slate-800 text-navy-900 dark:text-white' },
]

const PIE_COLORS = ['#0F1F38', '#10B981', '#3B82F6', '#F59E0B', '#8B5CF6', '#EC4899']

function formatINR(value) {
  return new Intl.NumberFormat('en-IN', {
    style: 'currency',
    currency: 'INR',
    minimumFractionDigits: 2,
  }).format(Number(value || 0))
}

export default function CustomerDashboard() {
  const { user } = useAuth()
  const [summary, setSummary] = useState(null)
  const [notifications, setNotifications] = useState([])
  const [loading, setLoading] = useState(true)

  useEffect(() => {
    Promise.all([
      api.get('/dashboard/customer'),
      api.get('/notifications?page=0&size=4'),
    ])
      .then(([sumRes, notifRes]) => {
        setSummary(sumRes.data?.data)
        setNotifications(notifRes.data?.data?.content || [])
      })
      .catch((err) => toast.error(extractErrorMessage(err, 'Failed to load dashboard data')))
      .finally(() => setLoading(false))
  }, [])

  const accounts = summary?.accounts || []
  const recentTxns = summary?.recentTransactions || []
  const monthlyChart = summary?.monthlyChart || []
  const categoryBreakdown = summary?.categoryBreakdown || []

  return (
    <DashboardLayout
      title={`Welcome, ${user?.firstName || 'Customer'}`}
      subtitle="Live balances, accounts, monthly analytics, and recent activity"
    >
      <div className="space-y-6">
        {/* Top KPI Row */}
        <div className="grid sm:grid-cols-2 lg:grid-cols-3 xl:grid-cols-6 gap-4">
          <div className="bg-white dark:bg-slate-900 rounded-2xl p-5 border border-slate-200 dark:border-slate-800 shadow-card">
            <div className="flex items-center justify-between text-xs text-slate-500">
              <span>Total Balance</span>
              <Wallet className="w-4 h-4 text-emerald-500" />
            </div>
            <p className="mt-2 text-xl font-extrabold text-navy-900 dark:text-white">
              {loading ? '—' : formatINR(summary?.totalBalance)}
            </p>
            <p className="mt-1 text-[11px] text-slate-400">
              {summary?.activeAccountCount ?? 0} active account(s)
            </p>
          </div>

          <div className="bg-white dark:bg-slate-900 rounded-2xl p-5 border border-slate-200 dark:border-slate-800 shadow-card">
            <div className="flex items-center justify-between text-xs text-slate-500">
              <span>Savings Balance</span>
              <CreditCard className="w-4 h-4 text-navy-700 dark:text-slate-300" />
            </div>
            <p className="mt-2 text-xl font-extrabold text-navy-900 dark:text-white">
              {loading ? '—' : formatINR(summary?.savingsBalance)}
            </p>
            <p className="mt-1 text-[11px] text-slate-400">SAVINGS accounts</p>
          </div>

          <div className="bg-white dark:bg-slate-900 rounded-2xl p-5 border border-slate-200 dark:border-slate-800 shadow-card">
            <div className="flex items-center justify-between text-xs text-slate-500">
              <span>Current Balance</span>
              <CreditCard className="w-4 h-4 text-blue-500" />
            </div>
            <p className="mt-2 text-xl font-extrabold text-navy-900 dark:text-white">
              {loading ? '—' : formatINR(summary?.currentBalance)}
            </p>
            <p className="mt-1 text-[11px] text-slate-400">CURRENT accounts</p>
          </div>

          <div className="bg-white dark:bg-slate-900 rounded-2xl p-5 border border-slate-200 dark:border-slate-800 shadow-card">
            <div className="flex items-center justify-between text-xs text-slate-500">
              <span>Total Incoming</span>
              <TrendingUp className="w-4 h-4 text-emerald-500" />
            </div>
            <p className="mt-2 text-xl font-extrabold text-emerald-600 dark:text-emerald-400">
              {loading ? '—' : formatINR(summary?.totalIncoming)}
            </p>
            <p className="mt-1 text-[11px] text-slate-400">Month: {loading ? '—' : formatINR(summary?.monthlyIncome)}</p>
          </div>

          <div className="bg-white dark:bg-slate-900 rounded-2xl p-5 border border-slate-200 dark:border-slate-800 shadow-card">
            <div className="flex items-center justify-between text-xs text-slate-500">
              <span>Total Outgoing</span>
              <TrendingDown className="w-4 h-4 text-rose-500" />
            </div>
            <p className="mt-2 text-xl font-extrabold text-navy-900 dark:text-white">
              {loading ? '—' : formatINR(summary?.totalOutgoing)}
            </p>
            <p className="mt-1 text-[11px] text-slate-400">Month: {loading ? '—' : formatINR(summary?.monthlyExpense)}</p>
          </div>

          <div className="bg-white dark:bg-slate-900 rounded-2xl p-5 border border-slate-200 dark:border-slate-800 shadow-card">
            <div className="flex items-center justify-between text-xs text-slate-500">
              <span>KYC Status</span>
              <BadgeCheck className="w-4 h-4 text-emerald-500" />
            </div>
            <p className="mt-2 text-xl font-extrabold text-navy-900 dark:text-white">{user?.kycStatus}</p>
            <Link to="/dashboard/kyc" className="mt-1 inline-block text-[11px] font-semibold text-emerald-600">
              {user?.kycStatus === 'VERIFIED' ? 'Verified →' : 'Verify KYC →'}
            </Link>
          </div>
        </div>

        {/* Quick Actions */}
        <div className="bg-white dark:bg-slate-900 rounded-2xl p-5 border border-slate-200 dark:border-slate-800 shadow-card">
          <h2 className="text-sm font-bold text-navy-900 dark:text-white mb-3.5">Quick Actions</h2>
          <div className="grid grid-cols-2 sm:grid-cols-4 lg:grid-cols-7 gap-3">
            {QUICK_ACTIONS.map((action) => {
              const Icon = action.icon
              return (
                <Link
                  key={action.label}
                  to={action.to}
                  className={`rounded-2xl p-3.5 flex flex-col items-center justify-center text-center gap-2 transition hover:opacity-90 ${action.tone}`}
                >
                  <Icon className="w-5 h-5" />
                  <span className="text-xs font-semibold leading-tight">{action.label}</span>
                </Link>
              )
            })}
          </div>
        </div>

        {/* Active Loans & Upcoming EMI Summary */}
        <div className="grid md:grid-cols-3 gap-4">
          <div className="bg-white dark:bg-slate-900 rounded-2xl p-5 border border-slate-200 dark:border-slate-800 shadow-card flex items-center justify-between">
            <div>
              <p className="text-xs text-slate-500">Active Loans</p>
              <p className="mt-1 text-2xl font-extrabold text-navy-900 dark:text-white">
                {loading ? '—' : summary?.activeLoanCount ?? 0}
              </p>
              <Link to="/dashboard/repayments" className="text-[11px] font-semibold text-emerald-600 hover:underline">
                Manage Repayments →
              </Link>
            </div>
            <Landmark className="w-8 h-8 text-emerald-500/80" />
          </div>

          <div className="bg-white dark:bg-slate-900 rounded-2xl p-5 border border-slate-200 dark:border-slate-800 shadow-card flex items-center justify-between">
            <div>
              <p className="text-xs text-slate-500">Outstanding Loan Principal</p>
              <p className="mt-1 text-2xl font-extrabold text-navy-900 dark:text-white">
                {loading ? '—' : formatINR(summary?.outstandingLoanAmount)}
              </p>
              <p className="text-[11px] text-slate-400">Across active disbursed loans</p>
            </div>
            <CalendarClock className="w-8 h-8 text-navy-700/70 dark:text-slate-300" />
          </div>

          <div className="bg-white dark:bg-slate-900 rounded-2xl p-5 border border-slate-200 dark:border-slate-800 shadow-card flex items-center justify-between">
            <div>
              <p className="text-xs text-slate-500">
                Next EMI {summary?.upcomingEmiDueDate ? `(Due ${summary.upcomingEmiDueDate})` : ''}
              </p>
              <p className="mt-1 text-2xl font-extrabold text-navy-900 dark:text-white">
                {loading ? '—' : formatINR(summary?.upcomingEmiAmount)}
              </p>
              {(summary?.overdueEmiCount ?? 0) > 0 ? (
                <Link to="/dashboard/repayments" className="text-[11px] font-bold text-rose-500 hover:underline">
                  {summary.overdueEmiCount} overdue EMI(s) — Pay now →
                </Link>
              ) : (
                <Link to="/dashboard/repayments" className="text-[11px] font-semibold text-emerald-600 hover:underline">
                  View Schedule →
                </Link>
              )}
            </div>
            <CreditCard className="w-8 h-8 text-amber-500/80" />
          </div>
        </div>

        {/* Accounts & Monthly Analytics */}
        <div className="grid lg:grid-cols-12 gap-6">
          {/* Monthly Income vs Expense Chart */}
          <div className="lg:col-span-7 bg-white dark:bg-slate-900 rounded-2xl p-6 border border-slate-200 dark:border-slate-800 shadow-card">
            <div className="flex items-center justify-between mb-4">
              <div>
                <h2 className="text-base font-bold text-navy-900 dark:text-white">Income vs Expenses (6 Months)</h2>
                <p className="text-xs text-slate-500">Aggregated from double-entry ledger transactions</p>
              </div>
              <Link to="/dashboard/transactions" className="text-xs font-semibold text-emerald-600">
                All Transactions →
              </Link>
            </div>
            <div className="h-64">
              <ResponsiveContainer width="100%" height="100%">
                <BarChart data={monthlyChart}>
                  <CartesianGrid strokeDasharray="3 3" stroke="#e2e8f0" vertical={false} />
                  <XAxis dataKey="month" tick={{ fontSize: 12 }} />
                  <YAxis tick={{ fontSize: 12 }} />
                  <Tooltip formatter={(v) => formatINR(v)} />
                  <Bar dataKey="income" name="Income" fill="#0F1F38" radius={[6, 6, 0, 0]} />
                  <Bar dataKey="expense" name="Expense" fill="#10B981" radius={[6, 6, 0, 0]} />
                </BarChart>
              </ResponsiveContainer>
            </div>
          </div>

          {/* My Accounts Cards */}
          <div className="lg:col-span-5 bg-white dark:bg-slate-900 rounded-2xl p-6 border border-slate-200 dark:border-slate-800 shadow-card flex flex-col justify-between">
            <div>
              <div className="flex items-center justify-between mb-4">
                <h2 className="text-base font-bold text-navy-900 dark:text-white">My Accounts</h2>
                <Link to="/dashboard/accounts" className="text-xs font-semibold text-emerald-600">
                  Manage Accounts →
                </Link>
              </div>
              {loading ? (
                <div className="h-36 rounded-2xl bg-slate-100 dark:bg-slate-800 animate-pulse" />
              ) : accounts.length === 0 ? (
                <div className="p-6 rounded-2xl border border-dashed border-slate-200 dark:border-slate-700 text-center space-y-2">
                  <CreditCard className="w-8 h-8 text-slate-400 mx-auto" />
                  <p className="text-sm font-medium text-slate-600 dark:text-slate-300">No bank accounts yet</p>
                  <Link
                    to="/dashboard/accounts"
                    className="inline-block text-xs font-semibold text-emerald-600 hover:underline"
                  >
                    Open a Savings or Current account
                  </Link>
                </div>
              ) : (
                <div className="space-y-3">
                  {accounts.slice(0, 2).map((acc, idx) => (
                    <div
                      key={acc.id}
                      className={`rounded-2xl p-4 text-white ${
                        idx === 0
                          ? 'bg-gradient-to-br from-navy-900 via-navy-800 to-emerald-800'
                          : 'bg-gradient-to-br from-slate-800 to-slate-900'
                      }`}
                    >
                      <div className="flex items-center justify-between text-xs opacity-80">
                        <span>{acc.accountType} ACCOUNT</span>
                        <span className="px-2 py-0.5 rounded-full bg-white/15 font-semibold">{acc.status}</span>
                      </div>
                      <p className="mt-2 text-2xl font-extrabold">{formatINR(acc.balance)}</p>
                      <div className="mt-3 flex items-center justify-between text-xs opacity-85 font-mono">
                        <span>{acc.accountNumber}</span>
                        <span>IFSC: {acc.ifscCode}</span>
                      </div>
                    </div>
                  ))}
                </div>
              )}
            </div>

            {categoryBreakdown.length > 0 && (
              <div className="mt-5 pt-4 border-t border-slate-100 dark:border-slate-800 flex items-center gap-4">
                <div className="w-20 h-20 shrink-0">
                  <ResponsiveContainer width="100%" height="100%">
                    <PieChart>
                      <Pie data={categoryBreakdown} dataKey="amount" nameKey="category" innerRadius={22} outerRadius={36}>
                        {categoryBreakdown.map((entry, idx) => (
                          <Cell key={entry.category} fill={PIE_COLORS[idx % PIE_COLORS.length]} />
                        ))}
                      </Pie>
                    </PieChart>
                  </ResponsiveContainer>
                </div>
                <div className="flex-1 space-y-1 text-xs">
                  <p className="font-semibold text-navy-900 dark:text-white">This Month Spending</p>
                  {categoryBreakdown.slice(0, 3).map((c, idx) => (
                    <div key={c.category} className="flex justify-between text-slate-600 dark:text-slate-300">
                      <span className="flex items-center gap-1.5">
                        <span
                          className="w-2 h-2 rounded-full"
                          style={{ backgroundColor: PIE_COLORS[idx % PIE_COLORS.length] }}
                        />
                        {c.category}
                      </span>
                      <span className="font-semibold">{formatINR(c.amount)}</span>
                    </div>
                  ))}
                </div>
              </div>
            )}
          </div>
        </div>

        {/* Bottom Grid: Recent Transactions & Notifications */}
        <div className="grid lg:grid-cols-12 gap-6">
          <div className="lg:col-span-7 bg-white dark:bg-slate-900 rounded-2xl p-6 border border-slate-200 dark:border-slate-800 shadow-card">
            <div className="flex items-center justify-between mb-4">
              <h2 className="text-base font-bold text-navy-900 dark:text-white">Recent Transactions</h2>
              <Link to="/dashboard/transactions" className="text-xs font-semibold text-emerald-600">
                View History →
              </Link>
            </div>
            {recentTxns.length === 0 ? (
              <div className="text-center py-8 text-sm text-slate-500">
                <ArrowLeftRight className="w-8 h-8 mx-auto text-slate-300 mb-2" />
                No transactions recorded yet.
              </div>
            ) : (
              <div className="divide-y divide-slate-100 dark:divide-slate-800">
                {recentTxns.map((t) => {
                  const isCredit = t.directionForUser === 'CREDIT'
                  return (
                    <div key={t.id} className="py-3 flex items-center justify-between gap-3">
                      <div className="flex items-center gap-3 min-w-0">
                        <div
                          className={`w-9 h-9 rounded-xl flex items-center justify-center shrink-0 ${
                            isCredit
                              ? 'bg-emerald-500/15 text-emerald-600'
                              : 'bg-slate-100 dark:bg-slate-800 text-navy-900 dark:text-slate-200'
                          }`}
                        >
                          {isCredit ? <ArrowDownLeft className="w-4 h-4" /> : <ArrowUpRight className="w-4 h-4" />}
                        </div>
                        <div className="truncate">
                          <p className="text-sm font-semibold text-navy-900 dark:text-white truncate">
                            {t.description || t.transactionType}
                          </p>
                          <p className="text-xs text-slate-400">
                            {t.referenceNumber} · {new Date(t.createdAt).toLocaleDateString()}
                          </p>
                        </div>
                      </div>
                      <div className="text-right shrink-0">
                        <p
                          className={`text-sm font-bold ${
                            isCredit ? 'text-emerald-600 dark:text-emerald-400' : 'text-navy-900 dark:text-white'
                          }`}
                        >
                          {isCredit ? '+' : t.directionForUser === 'DEBIT' ? '-' : ''}
                          {formatINR(t.amount)}
                        </p>
                        <span className="text-[10px] px-2 py-0.5 rounded-full bg-slate-100 dark:bg-slate-800 text-slate-600 dark:text-slate-300 font-semibold">
                          {t.transactionType}
                        </span>
                      </div>
                    </div>
                  )
                })}
              </div>
            )}
          </div>

          <div className="lg:col-span-5 bg-white dark:bg-slate-900 rounded-2xl p-6 border border-slate-200 dark:border-slate-800 shadow-card">
            <div className="flex items-center justify-between mb-4">
              <h2 className="text-base font-bold text-navy-900 dark:text-white flex items-center gap-2">
                <Bell className="w-4 h-4 text-emerald-500" /> Notifications
              </h2>
              <Link to="/dashboard/notifications" className="text-xs font-semibold text-emerald-600">
                View all
              </Link>
            </div>
            {notifications.length === 0 ? (
              <div className="text-center py-8 text-sm text-slate-500">No notifications yet.</div>
            ) : (
              <div className="space-y-2.5">
                {notifications.map((n) => (
                  <div
                    key={n.id}
                    className="p-3.5 rounded-xl border border-slate-100 dark:border-slate-800 bg-slate-50/60 dark:bg-slate-800/40"
                  >
                    <div className="flex items-center justify-between gap-2">
                      <span className="text-sm font-semibold text-navy-900 dark:text-white">{n.title}</span>
                      <span className="text-[10px] px-2 py-0.5 rounded-full bg-emerald-500/10 text-emerald-600 font-semibold">
                        {n.category}
                      </span>
                    </div>
                    <p className="text-xs text-slate-600 dark:text-slate-400 mt-1">{n.message}</p>
                  </div>
                ))}
              </div>
            )}
          </div>
        </div>
      </div>
    </DashboardLayout>
  )
}
