import { useEffect, useState } from 'react'
import { Briefcase, CheckCircle2, Clock, ShieldAlert, XCircle } from 'lucide-react'
import DashboardLayout from '../components/DashboardLayout'
import api from '../lib/api'

export default function LoanOfficerDashboard() {
  const [overview, setOverview] = useState(null)
  const [loading, setLoading] = useState(true)

  useEffect(() => {
    api
      .get('/officer/overview')
      .then((res) => setOverview(res.data?.data))
      .catch(() => {})
      .finally(() => setLoading(false))
  }, [])

  const cards = [
    { label: 'Pending Applications', value: overview?.pendingApplications ?? 0, icon: Clock, color: 'text-amber-500' },
    { label: 'Awaiting Verification', value: overview?.awaitingVerification ?? 0, icon: Briefcase, color: 'text-blue-500' },
    { label: 'Approved Loans', value: overview?.approvedLoans ?? 0, icon: CheckCircle2, color: 'text-emerald-500' },
    { label: 'Rejected Loans', value: overview?.rejectedLoans ?? 0, icon: XCircle, color: 'text-rose-500' },
    { label: 'High-Risk Queue', value: overview?.highRiskApplications ?? 0, icon: ShieldAlert, color: 'text-orange-500' },
  ]

  return (
    <DashboardLayout
      title="Loan Officer Underwriting Console"
      subtitle="Verify KYC documents, assess credit risk, and review loan applications"
    >
      <div className="space-y-6">
        <div className="grid sm:grid-cols-2 lg:grid-cols-5 gap-4">
          {cards.map((c) => {
            const Icon = c.icon
            return (
              <div
                key={c.label}
                className="bg-white dark:bg-slate-900 rounded-2xl p-5 border border-slate-200 dark:border-slate-800 shadow-card"
              >
                <div className="flex items-center justify-between text-xs text-slate-500">
                  <span>{c.label}</span>
                  <Icon className={`w-4 h-4 ${c.color}`} />
                </div>
                {loading ? (
                  <div className="h-8 w-16 mt-2 bg-slate-100 dark:bg-slate-800 rounded animate-pulse" />
                ) : (
                  <p className="mt-2 text-2xl font-extrabold text-navy-900 dark:text-white">{c.value}</p>
                )}
              </div>
            )
          })}
        </div>

        <div className="bg-white dark:bg-slate-900 rounded-2xl p-6 border border-slate-200 dark:border-slate-800 shadow-card">
          <h2 className="text-base font-bold text-navy-900 dark:text-white">Loan Requests Queue</h2>
          <p className="text-sm text-slate-500 dark:text-slate-400 mt-1">
            Phase 1 role authorization verified via <code className="text-xs px-1.5 py-0.5 rounded bg-slate-100 dark:bg-slate-800">/api/officer/overview</code>.
            Loan origination, KYC document verification, and credit risk scoring queues connect here in Phase 3 &amp; 4.
          </p>
        </div>
      </div>
    </DashboardLayout>
  )
}
