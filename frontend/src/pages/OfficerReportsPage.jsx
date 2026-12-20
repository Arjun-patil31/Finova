import { useCallback, useEffect, useState } from 'react'
import toast from 'react-hot-toast'
import { FileBarChart, FileText } from 'lucide-react'
import DashboardLayout from '../components/DashboardLayout'
import api, { extractErrorMessage } from '../lib/api'

function formatINR(value) {
  return new Intl.NumberFormat('en-IN', {
    style: 'currency',
    currency: 'INR',
    maximumFractionDigits: 0,
  }).format(Number(value || 0))
}

async function downloadPdf(url, filename) {
  try {
    const res = await api.get(url, { responseType: 'blob' })
    const blobUrl = URL.createObjectURL(res.data)
    const a = document.createElement('a')
    a.href = blobUrl
    a.download = filename
    document.body.appendChild(a)
    a.click()
    a.remove()
    URL.revokeObjectURL(blobUrl)
    toast.success(`Downloaded ${filename}`)
  } catch (err) {
    toast.error(extractErrorMessage(err))
  }
}

export default function OfficerReportsPage() {
  const [applications, setApplications] = useState([])
  const [loans, setLoans] = useState([])
  const [loading, setLoading] = useState(true)

  const load = useCallback(async () => {
    setLoading(true)
    try {
      const [appRes, loanRes] = await Promise.all([
        api.get('/officer/applications?page=0&size=25'),
        api.get('/officer/loans?page=0&size=25'),
      ])
      setApplications(appRes.data?.data?.content || [])
      setLoans(loanRes.data?.data?.content || [])
    } catch (err) {
      toast.error(extractErrorMessage(err))
    } finally {
      setLoading(false)
    }
  }, [])

  useEffect(() => {
    load()
  }, [load])

  return (
    <DashboardLayout
      title="Loan Assessment & Underwriting Reports"
      subtitle="Generate OpenPDF risk assessments, approval letters, EMI schedules, and closure certificates"
    >
      <div className="space-y-6">
        <div className="bg-white dark:bg-slate-900 rounded-2xl border border-slate-200 dark:border-slate-800 shadow-card overflow-hidden">
          <div className="p-5 border-b border-slate-200 dark:border-slate-800 flex items-center gap-2">
            <FileBarChart className="w-5 h-5 text-emerald-500" />
            <h2 className="text-base font-bold text-navy-900 dark:text-white">Application Risk &amp; Approval PDFs</h2>
          </div>
          <div className="overflow-x-auto">
            <table className="w-full text-left text-xs sm:text-sm">
              <thead className="bg-slate-50 dark:bg-slate-800/50 text-slate-500 border-b border-slate-200 dark:border-slate-800">
                <tr>
                  <th className="py-3 px-4 font-semibold">Application #</th>
                  <th className="py-3 px-4 font-semibold">Applicant</th>
                  <th className="py-3 px-4 font-semibold">Amount</th>
                  <th className="py-3 px-4 font-semibold">Status</th>
                  <th className="py-3 px-4 font-semibold text-right">PDF Reports</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100 dark:divide-slate-800">
                {loading ? (
                  <tr><td colSpan={5} className="py-8 text-center text-slate-400">Loading applications...</td></tr>
                ) : (
                  applications.map((a) => (
                    <tr key={a.id}>
                      <td className="py-3 px-4 font-mono text-xs font-bold">{a.applicationNumber}</td>
                      <td className="py-3 px-4">{a.applicantName}</td>
                      <td className="py-3 px-4 font-semibold">{formatINR(a.requestedAmount)}</td>
                      <td className="py-3 px-4 text-xs">{a.status}</td>
                      <td className="py-3 px-4 text-right space-x-2">
                        <button
                          type="button"
                          onClick={() =>
                            downloadPdf(`/reports/loans/applications/${a.id}/risk-assessment`, `${a.applicationNumber}-risk.pdf`)
                          }
                          className="inline-flex items-center gap-1 px-3 py-1.5 rounded-lg bg-slate-100 dark:bg-slate-800 text-xs font-semibold"
                        >
                          <FileText className="w-3.5 h-3.5 text-emerald-500" /> Risk PDF
                        </button>
                        {(a.status === 'APPROVED' || a.status === 'ACTIVE' || a.status === 'CLOSED') && (
                          <button
                            type="button"
                            onClick={() =>
                              downloadPdf(`/reports/loans/applications/${a.id}/approval-letter`, `${a.applicationNumber}-approval.pdf`)
                            }
                            className="inline-flex items-center gap-1 px-3 py-1.5 rounded-lg bg-emerald-500/15 text-emerald-600 text-xs font-semibold"
                          >
                            Approval Letter
                          </button>
                        )}
                      </td>
                    </tr>
                  ))
                )}
              </tbody>
            </table>
          </div>
        </div>

        <div className="bg-white dark:bg-slate-900 rounded-2xl border border-slate-200 dark:border-slate-800 shadow-card overflow-hidden">
          <div className="p-5 border-b border-slate-200 dark:border-slate-800">
            <h2 className="text-base font-bold text-navy-900 dark:text-white">Disbursed Loan Schedules &amp; Certificates</h2>
          </div>
          <div className="overflow-x-auto">
            <table className="w-full text-left text-xs sm:text-sm">
              <thead className="bg-slate-50 dark:bg-slate-800/50 text-slate-500 border-b border-slate-200 dark:border-slate-800">
                <tr>
                  <th className="py-3 px-4 font-semibold">Loan #</th>
                  <th className="py-3 px-4 font-semibold">Borrower</th>
                  <th className="py-3 px-4 font-semibold">Principal</th>
                  <th className="py-3 px-4 font-semibold">Status</th>
                  <th className="py-3 px-4 font-semibold text-right">PDF Reports</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100 dark:divide-slate-800">
                {loans.map((l) => (
                  <tr key={l.id}>
                    <td className="py-3 px-4 font-mono text-xs font-bold">{l.loanNumber}</td>
                    <td className="py-3 px-4">{l.borrowerName}</td>
                    <td className="py-3 px-4 font-semibold">{formatINR(l.principalAmount)}</td>
                    <td className="py-3 px-4 text-xs">{l.status}</td>
                    <td className="py-3 px-4 text-right space-x-2">
                      <button
                        type="button"
                        onClick={() => downloadPdf(`/reports/loans/${l.id}/schedule`, `${l.loanNumber}-schedule.pdf`)}
                        className="px-3 py-1.5 rounded-lg bg-slate-100 dark:bg-slate-800 text-xs font-semibold"
                      >
                        EMI Schedule
                      </button>
                      <button
                        type="button"
                        onClick={() =>
                          downloadPdf(`/reports/loans/${l.id}/repayment-statement`, `${l.loanNumber}-repayments.pdf`)
                        }
                        className="px-3 py-1.5 rounded-lg bg-slate-100 dark:bg-slate-800 text-xs font-semibold"
                      >
                        Repayments
                      </button>
                      {l.status === 'CLOSED' && (
                        <button
                          type="button"
                          onClick={() =>
                            downloadPdf(`/reports/loans/${l.id}/closure-certificate`, `${l.loanNumber}-closure.pdf`)
                          }
                          className="px-3 py-1.5 rounded-lg bg-emerald-500/15 text-emerald-600 text-xs font-semibold"
                        >
                          Closure Certificate
                        </button>
                      )}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
      </div>
    </DashboardLayout>
  )
}
