import { useCallback, useEffect, useState } from 'react'
import toast from 'react-hot-toast'
import { Banknote, CheckCircle2, Eye, FileWarning, RefreshCw, ShieldCheck, X, XCircle } from 'lucide-react'
import DashboardLayout from '../components/DashboardLayout'
import api, { extractErrorMessage } from '../lib/api'

function formatINR(value) {
  return new Intl.NumberFormat('en-IN', {
    style: 'currency',
    currency: 'INR',
    maximumFractionDigits: 0,
  }).format(Number(value || 0))
}

export default function OfficerApplicationsPage() {
  const [applications, setApplications] = useState([])
  const [statusFilter, setStatusFilter] = useState('')
  const [loading, setLoading] = useState(true)
  const [selected, setSelected] = useState(null)
  const [reason, setReason] = useState('')
  const [acting, setActing] = useState(false)

  const loadList = useCallback(async () => {
    setLoading(true)
    try {
      const params = new URLSearchParams({ page: '0', size: '30' })
      if (statusFilter) params.set('status', statusFilter)
      const res = await api.get(`/officer/applications?${params.toString()}`)
      setApplications(res.data?.data?.content || [])
    } catch (err) {
      toast.error(extractErrorMessage(err))
    } finally {
      setLoading(false)
    }
  }, [statusFilter])

  useEffect(() => {
    loadList()
  }, [loadList])

  const openReview = async (id) => {
    try {
      const res = await api.get(`/officer/applications/${id}`)
      setSelected(res.data?.data)
      setReason('')
    } catch (err) {
      toast.error(extractErrorMessage(err))
    }
  }

  const runAction = async (action, requireReason = false) => {
    if (!selected) return
    if (requireReason && (!reason.trim() || reason.trim().length < 4)) {
      toast.error('Please enter a clear reason/note (at least 4 characters)')
      return
    }
    setActing(true)
    try {
      const body = reason.trim() ? { reason: reason.trim() } : {}
      const res = await api.post(`/officer/applications/${selected.id}/${action}`, body)
      setSelected(res.data?.data)
      setReason('')
      toast.success(`Application ${action.replace('-', ' ')} completed`)
      loadList()
    } catch (err) {
      toast.error(extractErrorMessage(err))
    } finally {
      setActing(false)
    }
  }

  const handleDisburse = async () => {
    if (!selected) return
    setActing(true)
    try {
      const res = await api.post(`/officer/applications/${selected.id}/disburse`, {})
      const loan = res.data?.data
      toast.success(`Disbursed loan ${loan?.loanNumber || ''} to customer account!`)
      setSelected(null)
      loadList()
    } catch (err) {
      toast.error(extractErrorMessage(err))
    } finally {
      setActing(false)
    }
  }

  const previewDoc = async (docId) => {
    try {
      const res = await api.get(`/loans/documents/${docId}/file`, { responseType: 'blob' })
      window.open(URL.createObjectURL(res.data), '_blank', 'noopener,noreferrer')
    } catch (err) {
      toast.error(extractErrorMessage(err))
    }
  }

  return (
    <DashboardLayout
      title="Loan Applications Review"
      subtitle="Verify supporting documents, evaluate 100-point risk scores, and make underwriting decisions"
    >
      <div className="bg-white dark:bg-slate-900 rounded-2xl border border-slate-200 dark:border-slate-800 shadow-card overflow-hidden">
        <div className="p-5 border-b border-slate-200 dark:border-slate-800 flex flex-wrap items-center justify-between gap-3">
          <h2 className="text-base font-bold text-navy-900 dark:text-white">Underwriting Queue</h2>
          <select
            value={statusFilter}
            onChange={(e) => setStatusFilter(e.target.value)}
            className="px-3 py-2 rounded-xl border border-slate-200 dark:border-slate-700 bg-white dark:bg-slate-950 text-xs"
          >
            <option value="">All Statuses</option>
            <option value="PENDING">PENDING</option>
            <option value="DOCUMENTS_REQUIRED">DOCUMENTS_REQUIRED</option>
            <option value="VERIFIED">VERIFIED</option>
            <option value="APPROVED">APPROVED</option>
            <option value="ACTIVE">ACTIVE</option>
            <option value="CLOSED">CLOSED</option>
            <option value="REJECTED">REJECTED</option>
          </select>
        </div>

        <div className="overflow-x-auto">
          <table className="w-full text-left text-xs sm:text-sm">
            <thead className="bg-slate-50 dark:bg-slate-800/50 text-slate-500 border-b border-slate-200 dark:border-slate-800">
              <tr>
                <th className="py-3 px-4 font-semibold">Application #</th>
                <th className="py-3 px-4 font-semibold">Applicant</th>
                <th className="py-3 px-4 font-semibold">Loan Product</th>
                <th className="py-3 px-4 font-semibold">Amount</th>
                <th className="py-3 px-4 font-semibold">Risk Score</th>
                <th className="py-3 px-4 font-semibold">Status</th>
                <th className="py-3 px-4 font-semibold text-right">Action</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100 dark:divide-slate-800">
              {loading ? (
                <tr>
                  <td colSpan={7} className="py-10 text-center text-slate-400">
                    Loading loan applications...
                  </td>
                </tr>
              ) : applications.length === 0 ? (
                <tr>
                  <td colSpan={7} className="py-10 text-center text-slate-500">
                    No applications found.
                  </td>
                </tr>
              ) : (
                applications.map((app) => (
                  <tr key={app.id}>
                    <td className="py-3 px-4 font-mono text-xs font-bold">{app.applicationNumber}</td>
                    <td className="py-3 px-4">
                      <span className="font-semibold block">{app.applicantName}</span>
                      <span className="text-[11px] text-slate-400">KYC: {app.applicantKycStatus}</span>
                    </td>
                    <td className="py-3 px-4 text-xs">{app.agreedLoanName}</td>
                    <td className="py-3 px-4 font-bold">{formatINR(app.requestedAmount)}</td>
                    <td className="py-3 px-4 text-xs">
                      {app.riskAssessment ? (
                        <span
                          className={`px-2 py-0.5 rounded-full font-semibold ${
                            app.riskAssessment.riskCategory === 'LOW_RISK'
                              ? 'bg-emerald-500/10 text-emerald-600'
                              : app.riskAssessment.riskCategory === 'MEDIUM_RISK'
                              ? 'bg-amber-500/10 text-amber-600'
                              : 'bg-rose-500/10 text-rose-600'
                          }`}
                        >
                          {app.riskAssessment.totalScore}/100 ({app.riskAssessment.riskCategory})
                        </span>
                      ) : (
                        '—'
                      )}
                    </td>
                    <td className="py-3 px-4">
                      <span className="px-2 py-0.5 rounded-full bg-slate-100 dark:bg-slate-800 text-[11px] font-semibold">
                        {app.status}
                      </span>
                    </td>
                    <td className="py-3 px-4 text-right">
                      <button
                        type="button"
                        onClick={() => openReview(app.id)}
                        className="inline-flex items-center gap-1 text-xs font-semibold text-emerald-600 hover:underline"
                      >
                        <Eye className="w-3.5 h-3.5" /> Review
                      </button>
                    </td>
                  </tr>
                ))
              )}
            </tbody>
          </table>
        </div>
      </div>

      {/* Underwriting Modal */}
      {selected && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-950/60 p-4">
          <div className="w-full max-w-3xl bg-white dark:bg-slate-900 rounded-3xl p-6 border border-slate-200 dark:border-slate-800 max-h-[90vh] overflow-y-auto space-y-5">
            <div className="flex items-center justify-between">
              <div>
                <h3 className="text-lg font-bold text-navy-900 dark:text-white">
                  {selected.applicationNumber} — {selected.agreedLoanName}
                </h3>
                <p className="text-xs text-slate-500">
                  Applicant: <strong>{selected.applicantName}</strong> ({selected.applicantEmail}) · KYC:{' '}
                  <strong>{selected.applicantKycStatus}</strong> · Status: <strong>{selected.status}</strong>
                </p>
              </div>
              <button type="button" onClick={() => setSelected(null)}>
                <X className="w-5 h-5 text-slate-400" />
              </button>
            </div>

            <div className="grid sm:grid-cols-3 gap-3 text-xs bg-slate-50 dark:bg-slate-800/40 rounded-2xl p-4">
              <div><span className="text-slate-400 block">Requested</span><strong>{formatINR(selected.requestedAmount)}</strong></div>
              <div><span className="text-slate-400 block">Tenure / Rate</span><strong>{selected.tenureMonths}m @ {selected.agreedInterestRate}%</strong></div>
              <div><span className="text-slate-400 block">Monthly Income</span><strong>{formatINR(selected.monthlyIncome)}</strong></div>
              <div><span className="text-slate-400 block">Obligations</span><strong>{formatINR(selected.existingMonthlyObligations)}</strong></div>
              <div><span className="text-slate-400 block">Employment</span><strong>{selected.employmentType} ({selected.employmentYears}y)</strong></div>
              <div><span className="text-slate-400 block">Sim. Credit Score</span><strong>{selected.simulatedCreditScore}</strong></div>
            </div>

            {selected.riskAssessment && (
              <div className="rounded-2xl border border-slate-200 dark:border-slate-800 p-4 space-y-2.5 text-xs">
                <div className="flex items-center justify-between">
                  <span className="font-bold text-sm text-navy-900 dark:text-white">
                    Risk Score: {selected.riskAssessment.totalScore} / 100 ({selected.riskAssessment.riskCategory})
                  </span>
                  <button
                    type="button"
                    disabled={acting}
                    onClick={() => runAction('recalculate-risk')}
                    className="inline-flex items-center gap-1 text-emerald-600 font-semibold hover:underline"
                  >
                    <RefreshCw className="w-3.5 h-3.5" /> Recalculate
                  </button>
                </div>
                <div className="grid grid-cols-5 gap-2 text-center bg-slate-50 dark:bg-slate-800/50 rounded-xl p-2">
                  <div><span className="text-slate-400 block">Income</span><strong>{selected.riskAssessment.incomeScore}/25</strong></div>
                  <div><span className="text-slate-400 block">Credit</span><strong>{selected.riskAssessment.creditScorePoints}/30</strong></div>
                  <div><span className="text-slate-400 block">Employ</span><strong>{selected.riskAssessment.employmentScore}/15</strong></div>
                  <div><span className="text-slate-400 block">DTI</span><strong>{selected.riskAssessment.debtRatioScore}/20</strong></div>
                  <div><span className="text-slate-400 block">Repay</span><strong>{selected.riskAssessment.repaymentHistoryScore}/10</strong></div>
                </div>
                <p className="font-medium text-slate-700 dark:text-slate-300">
                  {selected.riskAssessment.eligibilityRecommendation}
                </p>
                <ul className="text-[11px] text-slate-500 list-disc pl-4 space-y-0.5">
                  {selected.riskAssessment.contributingFactors?.map((f) => (
                    <li key={f}>{f}</li>
                  ))}
                </ul>
              </div>
            )}

            {/* Supporting Docs */}
            <div>
              <h4 className="text-xs font-bold uppercase tracking-wider text-slate-500 mb-2">Supporting Documents</h4>
              {selected.documents?.length === 0 ? (
                <p className="text-xs text-slate-400">No supporting documents uploaded.</p>
              ) : (
                <div className="space-y-2">
                  {selected.documents?.map((d) => (
                    <div key={d.id} className="flex items-center justify-between p-2.5 rounded-xl border border-slate-200 dark:border-slate-800 text-xs">
                      <span><strong>{d.documentType}</strong> · {d.originalFilename}</span>
                      <button type="button" onClick={() => previewDoc(d.id)} className="text-emerald-600 font-semibold">
                        Preview
                      </button>
                    </div>
                  ))}
                </div>
              )}
            </div>

            {/* Officer Actions */}
            {selected.status === 'APPROVED' && (
              <div className="pt-3 border-t border-slate-200 dark:border-slate-800 flex items-center justify-between gap-3">
                <p className="text-xs text-slate-600 dark:text-slate-300">
                  Approved loan ready for atomic disbursement into the customer&apos;s bank account and EMI schedule creation.
                </p>
                <button
                  type="button"
                  disabled={acting}
                  onClick={handleDisburse}
                  className="inline-flex items-center gap-1.5 px-4 py-2.5 rounded-xl bg-emerald-500 hover:bg-emerald-600 text-navy-950 text-xs font-bold shrink-0"
                >
                  <Banknote className="w-4 h-4" /> Disburse Loan
                </button>
              </div>
            )}

            {(selected.status === 'PENDING' || selected.status === 'DOCUMENTS_REQUIRED' || selected.status === 'VERIFIED') && (
              <div className="space-y-3 pt-2 border-t border-slate-200 dark:border-slate-800">
                <textarea
                  rows={2}
                  value={reason}
                  onChange={(e) => setReason(e.target.value)}
                  placeholder="Enter verification notes, document request, or mandatory rejection reason..."
                  className="w-full px-3.5 py-2 rounded-xl border border-slate-200 dark:border-slate-700 bg-transparent text-xs outline-none"
                />
                <div className="flex flex-wrap gap-2">
                  {(selected.status === 'PENDING' || selected.status === 'DOCUMENTS_REQUIRED') && (
                    <button
                      type="button"
                      disabled={acting}
                      onClick={() => runAction('verify')}
                      className="inline-flex items-center gap-1.5 px-4 py-2 rounded-xl bg-blue-600 hover:bg-blue-700 text-white text-xs font-semibold"
                    >
                      <ShieldCheck className="w-4 h-4" /> Verify Application
                    </button>
                  )}
                  {(selected.status === 'PENDING' || selected.status === 'VERIFIED') && (
                    <button
                      type="button"
                      disabled={acting}
                      onClick={() => runAction('request-documents', true)}
                      className="inline-flex items-center gap-1.5 px-4 py-2 rounded-xl bg-amber-500 hover:bg-amber-600 text-navy-950 text-xs font-semibold"
                    >
                      <FileWarning className="w-4 h-4" /> Request Docs
                    </button>
                  )}
                  {selected.status === 'VERIFIED' && (
                    <button
                      type="button"
                      disabled={acting}
                      onClick={() => runAction('approve')}
                      className="inline-flex items-center gap-1.5 px-4 py-2 rounded-xl bg-emerald-500 hover:bg-emerald-600 text-navy-950 text-xs font-semibold"
                    >
                      <CheckCircle2 className="w-4 h-4" /> Approve Loan
                    </button>
                  )}
                  <button
                    type="button"
                    disabled={acting}
                    onClick={() => runAction('reject', true)}
                    className="inline-flex items-center gap-1.5 px-4 py-2 rounded-xl bg-rose-600 hover:bg-rose-700 text-white text-xs font-semibold"
                  >
                    <XCircle className="w-4 h-4" /> Reject
                  </button>
                </div>
              </div>
            )}
          </div>
        </div>
      )}
    </DashboardLayout>
  )
}
