import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import {
  ArrowLeftRight,
  BadgeCheck,
  Bell,
  Calculator,
  CalendarClock,
  FileSpreadsheet,
  Landmark,
  PlusCircle,
  Send,
  Users,
  Wallet,
} from 'lucide-react'
import DashboardLayout from '../components/DashboardLayout'
import { useAuth } from '../context/AuthContext'
import api from '../lib/api'

const QUICK_ACTIONS = [
  { label: 'Transfer Money', to: '/dashboard/transfer', icon: Send, tone: 'bg-navy-900 text-white' },
  { label: 'Add Demo Funds', to: '/dashboard/accounts', icon: PlusCircle, tone: 'bg-emerald-500 text-navy-950' },
  { label: 'Apply for Loan', to: '/dashboard/loans', icon: Landmark, tone: 'bg-slate-100 dark:bg-slate-800 text-navy-900 dark:text-white' },
  { label: 'Calculate EMI', to: '/dashboard/emi-calculator', icon: Calculator, tone: 'bg-slate-100 dark:bg-slate-800 text-navy-900 dark:text-white' },
  { label: 'Statements', to: '/dashboard/statements', icon: FileSpreadsheet, tone: 'bg-slate-100 dark:bg-slate-800 text-navy-900 dark:text-white' },
  { label: 'Beneficiaries', to: '/dashboard/beneficiaries', icon: Users, tone: 'bg-slate-100 dark:bg-slate-800 text-navy-900 dark:text-white' },
  { label: 'Pay EMI', to: '/dashboard/repayments', icon: CalendarClock, tone: 'bg-slate-100 dark:bg-slate-800 text-navy-900 dark:text-white' },
]

export default function CustomerDashboard() {
  const { user } = useAuth()
  const [notifications, setNotifications] = useState([])
  const [loading, setLoading] = useState(true)

  useEffect(() => {
    api
      .get('/notifications?page=0&size=5')
      .then((res) => setNotifications(res.data?.data?.content || []))
      .catch(() => {})
      .finally(() => setLoading(false))
  }, [])

  return (
    <DashboardLayout
      title={`Welcome, ${user?.firstName || 'Customer'}`}
      subtitle="Personal banking overview, KYC status, and quick actions"
    >
      <div className="space-y-6">
        {/* Top KPI Row */}
        <div className="grid sm:grid-cols-2 lg:grid-cols-4 gap-4">
          <div className="bg-white dark:bg-slate-900 rounded-2xl p-5 border border-slate-200 dark:border-slate-800 shadow-card">
            <div className="flex items-center justify-between text-xs text-slate-500">
              <span>Available Balance</span>
              <Wallet className="w-4 h-4 text-emerald-500" />
            </div>
            <p className="mt-2 text-2xl font-extrabold text-navy-900 dark:text-white">₹0.00</p>
            <p className="mt-1 text-xs text-slate-400">Open a Savings/Current account in Phase 2</p>
          </div>

          <div className="bg-white dark:bg-slate-900 rounded-2xl p-5 border border-slate-200 dark:border-slate-800 shadow-card">
            <div className="flex items-center justify-between text-xs text-slate-500">
              <span>KYC Verification</span>
              <BadgeCheck className="w-4 h-4 text-emerald-500" />
            </div>
            <p className="mt-2 text-2xl font-extrabold text-navy-900 dark:text-white">{user?.kycStatus}</p>
            <Link to="/dashboard/kyc" className="mt-1 inline-block text-xs font-semibold text-emerald-600">
              Manage KYC documents →
            </Link>
          </div>

          <div className="bg-white dark:bg-slate-900 rounded-2xl p-5 border border-slate-200 dark:border-slate-800 shadow-card">
            <div className="flex items-center justify-between text-xs text-slate-500">
              <span>Outstanding Loans</span>
              <Landmark className="w-4 h-4 text-navy-700 dark:text-slate-300" />
            </div>
            <p className="mt-2 text-2xl font-extrabold text-navy-900 dark:text-white">₹0.00</p>
            <p className="mt-1 text-xs text-slate-400">No active loan accounts yet</p>
          </div>

          <div className="bg-white dark:bg-slate-900 rounded-2xl p-5 border border-slate-200 dark:border-slate-800 shadow-card">
            <div className="flex items-center justify-between text-xs text-slate-500">
              <span>Upcoming EMI</span>
              <CalendarClock className="w-4 h-4 text-amber-500" />
            </div>
            <p className="mt-2 text-2xl font-extrabold text-navy-900 dark:text-white">None due</p>
            <Link to="/dashboard/emi-calculator" className="mt-1 inline-block text-xs font-semibold text-emerald-600">
              Simulate loan EMI →
            </Link>
          </div>
        </div>

        {/* Quick Actions */}
        <div className="bg-white dark:bg-slate-900 rounded-2xl p-6 border border-slate-200 dark:border-slate-800 shadow-card">
          <h2 className="text-base font-bold text-navy-900 dark:text-white mb-4">Quick Actions</h2>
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

        {/* Bottom Grid: Profile & Recent Notifications */}
        <div className="grid lg:grid-cols-12 gap-6">
          <div className="lg:col-span-5 bg-white dark:bg-slate-900 rounded-2xl p-6 border border-slate-200 dark:border-slate-800 shadow-card space-y-4">
            <div className="flex items-center justify-between">
              <h2 className="text-base font-bold text-navy-900 dark:text-white">Customer Profile</h2>
              <Link to="/dashboard/settings" className="text-xs font-semibold text-emerald-600">
                Edit Profile
              </Link>
            </div>
            <div className="space-y-2.5 text-sm">
              <div className="flex justify-between py-1.5 border-b border-slate-100 dark:border-slate-800">
                <span className="text-slate-500">Full Name</span>
                <span className="font-semibold text-navy-900 dark:text-white">{user?.fullName}</span>
              </div>
              <div className="flex justify-between py-1.5 border-b border-slate-100 dark:border-slate-800">
                <span className="text-slate-500">Email</span>
                <span className="font-medium">{user?.email}</span>
              </div>
              <div className="flex justify-between py-1.5 border-b border-slate-100 dark:border-slate-800">
                <span className="text-slate-500">Phone</span>
                <span className="font-medium">{user?.phone}</span>
              </div>
              <div className="flex justify-between py-1.5">
                <span className="text-slate-500">Email Verified</span>
                <span className={`font-semibold ${user?.emailVerified ? 'text-emerald-600' : 'text-amber-600'}`}>
                  {user?.emailVerified ? 'Verified' : 'Pending'}
                </span>
              </div>
            </div>
          </div>

          <div className="lg:col-span-7 bg-white dark:bg-slate-900 rounded-2xl p-6 border border-slate-200 dark:border-slate-800 shadow-card">
            <div className="flex items-center justify-between mb-4">
              <h2 className="text-base font-bold text-navy-900 dark:text-white flex items-center gap-2">
                <Bell className="w-4 h-4 text-emerald-500" /> Recent Notifications
              </h2>
              <Link to="/dashboard/notifications" className="text-xs font-semibold text-emerald-600">
                View all
              </Link>
            </div>
            {loading ? (
              <div className="space-y-2.5">
                <div className="h-12 rounded-xl bg-slate-100 dark:bg-slate-800 animate-pulse" />
                <div className="h-12 rounded-xl bg-slate-100 dark:bg-slate-800 animate-pulse" />
              </div>
            ) : notifications.length === 0 ? (
              <div className="text-center py-8 text-sm text-slate-500">
                <ArrowLeftRight className="w-8 h-8 mx-auto text-slate-300 mb-2" />
                No notifications yet.
              </div>
            ) : (
              <div className="space-y-2.5">
                {notifications.map((n) => (
                  <div
                    key={n.id}
                    className="p-3.5 rounded-xl border border-slate-100 dark:border-slate-800 bg-slate-50/60 dark:bg-slate-800/40"
                  >
                    <div className="flex items-center justify-between">
                      <span className="text-sm font-semibold text-navy-900 dark:text-white">{n.title}</span>
                      <span className="text-[11px] px-2 py-0.5 rounded-full bg-emerald-500/10 text-emerald-600 dark:text-emerald-400 font-semibold">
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
