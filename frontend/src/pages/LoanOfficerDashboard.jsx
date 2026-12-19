import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import toast from 'react-hot-toast'
import { BadgeCheck, Briefcase, CheckCircle2, Clock, FileWarning, ShieldAlert, XCircle } from 'lucide-react'
import { Cell, Pie, PieChart, ResponsiveContainer, Tooltip } from 'recharts'
import DashboardLayout from '../components/DashboardLayout'
import api, { extractErrorMessage } from '../lib/api'

function formatINR(value) {
  return new Intl.NumberFormat('en-IN', {
    style: 'currency',
    currency: 'INR',
    maximumFractionDigits: 0,
  }).format(Number(value || 0))
}

export default function LoanOfficerDashboard() {
  const [overview, setOverview] = useState(null)
  const [applications, setApplications] = useState([])
  const [loading, setLoading] = useState(true)

  useEffect(() => {
    Promise.all([api.get('/officer/overview'), api.get('/officer/applications?page=0&size=8')])
      .then(([ovRes, appRes]) => {
        setOverview(ovRes.data?.data)
        setApplications(appRes.data?.data?.content || [])
      })
      .catch((err) => toast.error(extractErrorMessage(err)))
      .finally(() => setLoading(false))
  }, [])

  const cards = [
    { label: 'Pending Review', value: overview?.awaitingVerification ?? 0, icon: Clock, color: 'text-amber-500' },
    { label: 'Verified Queue', value: overview?.verifiedAwaitingApproval ?? 0, icon: Briefcase, color: 'text-blue-500' },
    { label: 'Approved Ready', value: overview?.approvedLoans ?? 0, icon: CheckCircle2, color: 'text-emerald-500' },
    { label: 'Active Loans', value: overview?.activeLoans ?? 0, icon: BadgeCheck, color: 'text-emerald-600' },
    { label: 'Overdue EMIs', value: overview?.overdueEmis ?? 0, icon: ShieldAlert, color: 'text-rose-500' },
    { label: 'Rejected / Docs', value: (overview?.rejectedLoans ?? 0) + (overview?.documentsRequired ?? 0), icon: XCircle, color: 'text-slate-500' },
  ]

  const riskPoolData = [
    { name: 'LOW_RISK', value: overview?.riskPoolSummary?.LOW_RISK ?? 0, color: '#10B981' },
    { name: 'MEDIUM_RISK', value: overview?.riskPoolSummary?.MEDIUM_RISK ?? 0, color: '#F59E0B' },
    { name: 'HIGH_RISK', value: overview?.riskPoolSummary?.HIGH_RISK ?? 0, color: '#EF4444' },
  ]

  return (
    <DashboardLayout
      title="Loan Officer Underwriting Console"
      subtitle="Verify KYC documents, evaluate 100-point risk scores, and approve or reject loans"
    >
      <div className="space-y-6">
        <div className="grid sm:grid-cols-2 lg:grid-cols-6 gap-4">
          {cards.map((c) => {
            const Icon = c.icon
            return (
              <div
                key={c.label}
                className="bg-white dark:bg-slate-900 rounded-2xl p-4 border border-slate-200 dark:border-slate-800 shadow-card"
              >
                <div className="flex items-center justify-between text-xs text-slate-500">
                  <span>{c.label}</span>
                  <Icon className={`w-4 h-4 ${c.color}`} />
                </div>
                {loading ? (
                  <div className="h-8 w-12 mt-2 bg-slate-100 dark:bg-slate-800 rounded animate-pulse" />
                ) : (
                  <p className="mt-2 text-2xl font-extrabold text-navy-900 dark:text-white">{c.value}</p>
                )}
              </div>
            )
          })}
        </div>

        <div className="grid lg:grid-cols-12 gap-6">
          {/* Risk Pool Chart */}
          <div className="lg:col-span-4 bg-white dark:bg-slate-900 rounded-2xl p-6 border border-slate-200 dark:border-slate-800 shadow-card">
            <div className="flex items-center justify-between mb-3">
              <h2 className="text-base font-bold text-navy-900 dark:text-white flex items-center gap-2">
                <ShieldAlert className="w-4 h-4 text-emerald-500" /> Risk Pool Breakdown
              </h2>
              <Link to="/officer/risk" className="text-xs font-semibold text-emerald-600">
                Inspect →
              </Link>
            </div>
            <div className="h-48">
              <ResponsiveContainer width="100%" height="100%">
                <PieChart>
                  <Pie data={riskPoolData} dataKey="value" nameKey="name" innerRadius={48} outerRadius={72} paddingAngle={3}>
                    {riskPoolData.map((entry) => (
                      <Cell key={entry.name} fill={entry.color} />
                    ))}
                  </Pie>
                  <Tooltip />
                </PieChart>
              </ResponsiveContainer>
            </div>
            <div className="space-y-1.5 text-xs pt-2 border-t border-slate-100 dark:border-slate-800">
              {riskPoolData.map((r) => (
                <div key={r.name} className="flex justify-between">
                  <span className="flex items-center gap-2">
                    <span className="w-2.5 h-2.5 rounded-full" style={{ backgroundColor: r.color }} />
                    {r.name}
                  </span>
                  <span className="font-bold">{r.value}</span>
                </div>
              ))}
            </div>
          </div>

          {/* Loan Requests Table */}
          <div className="lg:col-span-8 bg-white dark:bg-slate-900 rounded-2xl border border-slate-200 dark:border-slate-800 shadow-card overflow-hidden">
            <div className="p-5 border-b border-slate-200 dark:border-slate-800 flex items-center justify-between">
              <h2 className="text-base font-bold text-navy-900 dark:text-white">Recent Loan Requests</h2>
              <div className="flex gap-3 text-xs font-semibold">
                <Link to="/officer/repayments" className="text-rose-600 hover:underline">
                  Overdue EMIs →
                </Link>
                <Link to="/officer/kyc" className="text-navy-700 dark:text-slate-300 hover:underline">
                  KYC Reviews →
                </Link>
                <Link to="/officer/applications" className="text-emerald-600 hover:underline">
                  All Applications →
                </Link>
              </div>
            </div>
            <div className="overflow-x-auto">
              <table className="w-full text-left text-xs sm:text-sm">
                <thead className="bg-slate-50 dark:bg-slate-800/50 text-slate-500 border-b border-slate-200 dark:border-slate-800">
                  <tr>
                    <th className="py-3 px-4 font-semibold">Application</th>
                    <th className="py-3 px-4 font-semibold">Applicant</th>
                    <th className="py-3 px-4 font-semibold">Amount</th>
                    <th className="py-3 px-4 font-semibold">Risk</th>
                    <th className="py-3 px-4 font-semibold">Status</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-100 dark:divide-slate-800">
                  {applications.map((app) => (
                    <tr key={app.id}>
                      <td className="py-3 px-4">
                        <span className="font-mono text-xs font-bold block">{app.applicationNumber}</span>
                        <span className="text-[11px] text-slate-400">{app.agreedLoanName}</span>
                      </td>
                      <td className="py-3 px-4">
                        <span className="font-semibold block">{app.applicantName}</span>
                        <span className="text-[11px] text-slate-400">KYC: {app.applicantKycStatus}</span>
                      </td>
                      <td className="py-3 px-4 font-bold">{formatINR(app.requestedAmount)}</td>
                      <td className="py-3 px-4 text-xs">
                        {app.riskAssessment ? `${app.riskAssessment.totalScore} (${app.riskAssessment.riskCategory})` : '—'}
                      </td>
                      <td className="py-3 px-4">
                        <span className="px-2 py-0.5 rounded-full bg-slate-100 dark:bg-slate-800 text-[11px] font-semibold">
                          {app.status}
                        </span>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </div>
        </div>
      </div>
    </DashboardLayout>
  )
}
