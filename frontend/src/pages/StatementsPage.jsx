import { useCallback, useEffect, useState } from 'react'
import toast from 'react-hot-toast'
import { Download, FileSpreadsheet, FileText, Landmark, Wallet } from 'lucide-react'
import DashboardLayout from '../components/DashboardLayout'
import api, { extractErrorMessage } from '../lib/api'

async function downloadBlob(url, filename) {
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
    toast.error(extractErrorMessage(err, 'Failed to download document'))
  }
}

export default function StatementsPage() {
  const [accounts, setAccounts] = useState([])
  const [loans, setLoans] = useState([])
  const [applications, setApplications] = useState([])
  const [selectedAccountId, setSelectedAccountId] = useState('')
  const [fromDate, setFromDate] = useState('')
  const [toDate, setToDate] = useState('')
  const [loading, setLoading] = useState(true)

  const load = useCallback(async () => {
    setLoading(true)
    try {
      const [accRes, loanRes, appRes] = await Promise.all([
        api.get('/accounts/me'),
        api.get('/emi/loans/me'),
        api.get('/loans/applications/me'),
      ])
      const accs = accRes.data?.data || []
      setAccounts(accs)
      setLoans(loanRes.data?.data || [])
      setApplications(appRes.data?.data || [])
      if (accs.length > 0) {
        setSelectedAccountId((prev) => prev || accs[0].id)
      }
    } catch (err) {
      toast.error(extractErrorMessage(err))
    } finally {
      setLoading(false)
    }
  }, [])

  useEffect(() => {
    load()
  }, [load])

  const dateQuery = () => {
    const p = new URLSearchParams()
    if (fromDate) p.set('from', fromDate)
    if (toDate) p.set('to', toDate)
    return p.toString()
  }

  return (
    <DashboardLayout
      title="Statements & Official PDF Reports"
      subtitle="Generate OpenPDF bank statements, CSV transaction exports, and loan certificates"
    >
      <div className="space-y-6">
        {/* Account & Transaction Statements */}
        <div className="bg-white dark:bg-slate-900 rounded-3xl p-6 border border-slate-200 dark:border-slate-800 shadow-card space-y-5">
          <div className="flex items-center gap-2">
            <Wallet className="w-5 h-5 text-emerald-500" />
            <h2 className="text-base font-bold text-navy-900 dark:text-white">
              Account &amp; Transaction Statements
            </h2>
          </div>

          <div className="grid sm:grid-cols-3 gap-4">
            <div>
              <label className="text-xs text-slate-500 block mb-1">Bank Account</label>
              <select
                value={selectedAccountId}
                onChange={(e) => setSelectedAccountId(e.target.value)}
                className="w-full px-3 py-2.5 rounded-xl border border-slate-200 dark:border-slate-700 bg-transparent text-xs"
              >
                {accounts.map((a) => (
                  <option key={a.id} value={a.id}>
                    {a.accountType} · {a.accountNumber} ({a.status})
                  </option>
                ))}
              </select>
            </div>
            <div>
              <label className="text-xs text-slate-500 block mb-1">From Date (Optional)</label>
              <input
                type="date"
                value={fromDate}
                onChange={(e) => setFromDate(e.target.value)}
                className="w-full px-3 py-2 rounded-xl border border-slate-200 dark:border-slate-700 bg-transparent text-xs"
              />
            </div>
            <div>
              <label className="text-xs text-slate-500 block mb-1">To Date (Optional)</label>
              <input
                type="date"
                value={toDate}
                onChange={(e) => setToDate(e.target.value)}
                className="w-full px-3 py-2 rounded-xl border border-slate-200 dark:border-slate-700 bg-transparent text-xs"
              />
            </div>
          </div>

          <div className="flex flex-wrap gap-3">
            <button
              type="button"
              disabled={!selectedAccountId}
              onClick={() => {
                const q = dateQuery()
                downloadBlob(
                  `/reports/accounts/${selectedAccountId}/statement${q ? '?' + q : ''}`,
                  `finova-account-statement.pdf`
                )
              }}
              className="inline-flex items-center gap-2 px-4 py-2.5 rounded-xl bg-navy-900 dark:bg-emerald-500 text-white dark:text-navy-950 text-xs font-semibold disabled:opacity-50"
            >
              <FileText className="w-4 h-4" /> Download Account Statement (PDF)
            </button>

            <button
              type="button"
              onClick={() => {
                const p = new URLSearchParams(dateQuery())
                if (selectedAccountId) p.set('accountId', selectedAccountId)
                downloadBlob(`/reports/transactions/statement?${p.toString()}`, 'finova-transactions-statement.pdf')
              }}
              className="inline-flex items-center gap-2 px-4 py-2.5 rounded-xl border border-slate-200 dark:border-slate-700 text-xs font-semibold hover:bg-slate-50 dark:hover:bg-slate-800"
            >
              <Download className="w-4 h-4 text-emerald-500" /> Date-Range Statement (PDF)
            </button>

            <button
              type="button"
              onClick={() => {
                const p = new URLSearchParams(dateQuery())
                if (selectedAccountId) p.set('accountId', selectedAccountId)
                downloadBlob(`/reports/transactions/csv?${p.toString()}`, 'finova-transactions.csv')
              }}
              className="inline-flex items-center gap-2 px-4 py-2.5 rounded-xl border border-slate-200 dark:border-slate-700 text-xs font-semibold hover:bg-slate-50 dark:hover:bg-slate-800"
            >
              <FileSpreadsheet className="w-4 h-4 text-emerald-500" /> Export Transactions (CSV)
            </button>
          </div>
        </div>

        {/* Loan Documents & Certificates */}
        <div className="grid lg:grid-cols-2 gap-6">
          <div className="bg-white dark:bg-slate-900 rounded-3xl p-6 border border-slate-200 dark:border-slate-800 shadow-card space-y-4">
            <h2 className="text-base font-bold text-navy-900 dark:text-white flex items-center gap-2">
              <Landmark className="w-4 h-4 text-emerald-500" /> Disbursed Loan Reports
            </h2>
            {loading ? (
              <div className="h-24 bg-slate-100 dark:bg-slate-800 rounded-2xl animate-pulse" />
            ) : loans.length === 0 ? (
              <p className="text-xs text-slate-500">No disbursed loans available yet.</p>
            ) : (
              <div className="space-y-3">
                {loans.map((l) => (
                  <div
                    key={l.id}
                    className="p-4 rounded-2xl border border-slate-200 dark:border-slate-800 flex flex-wrap items-center justify-between gap-3"
                  >
                    <div>
                      <p className="font-mono text-xs font-bold">{l.loanNumber}</p>
                      <p className="text-xs text-slate-500">{l.loanName} · {l.status}</p>
                    </div>
                    <div className="flex flex-wrap gap-2">
                      <button
                        type="button"
                        onClick={() => downloadBlob(`/reports/loans/${l.id}/schedule`, `${l.loanNumber}-schedule.pdf`)}
                        className="px-3 py-1.5 rounded-lg bg-slate-100 dark:bg-slate-800 text-xs font-semibold hover:bg-slate-200 dark:hover:bg-slate-700"
                      >
                        EMI Schedule PDF
                      </button>
                      <button
                        type="button"
                        onClick={() =>
                          downloadBlob(`/reports/loans/${l.id}/repayment-statement`, `${l.loanNumber}-repayments.pdf`)
                        }
                        className="px-3 py-1.5 rounded-lg bg-slate-100 dark:bg-slate-800 text-xs font-semibold hover:bg-slate-200 dark:hover:bg-slate-700"
                      >
                        Repayments PDF
                      </button>
                      {l.status === 'CLOSED' && (
                        <button
                          type="button"
                          onClick={() =>
                            downloadBlob(`/reports/loans/${l.id}/closure-certificate`, `${l.loanNumber}-closure.pdf`)
                          }
                          className="px-3 py-1.5 rounded-lg bg-emerald-500/15 text-emerald-600 text-xs font-semibold"
                        >
                          Closure Certificate
                        </button>
                      )}
                    </div>
                  </div>
                ))}
              </div>
            )}
          </div>

          <div className="bg-white dark:bg-slate-900 rounded-3xl p-6 border border-slate-200 dark:border-slate-800 shadow-card space-y-4">
            <h2 className="text-base font-bold text-navy-900 dark:text-white flex items-center gap-2">
              <FileText className="w-4 h-4 text-emerald-500" /> Approval Letters &amp; Risk Reports
            </h2>
            {loading ? (
              <div className="h-24 bg-slate-100 dark:bg-slate-800 rounded-2xl animate-pulse" />
            ) : applications.length === 0 ? (
              <p className="text-xs text-slate-500">No loan applications available yet.</p>
            ) : (
              <div className="space-y-3">
                {applications.map((a) => (
                  <div
                    key={a.id}
                    className="p-4 rounded-2xl border border-slate-200 dark:border-slate-800 flex flex-wrap items-center justify-between gap-3"
                  >
                    <div>
                      <p className="font-mono text-xs font-bold">{a.applicationNumber}</p>
                      <p className="text-xs text-slate-500">{a.agreedLoanName} · {a.status}</p>
                    </div>
                    <div className="flex flex-wrap gap-2">
                      <button
                        type="button"
                        onClick={() =>
                          downloadBlob(`/reports/loans/applications/${a.id}/risk-assessment`, `${a.applicationNumber}-risk.pdf`)
                        }
                        className="px-3 py-1.5 rounded-lg bg-slate-100 dark:bg-slate-800 text-xs font-semibold"
                      >
                        Risk Report PDF
                      </button>
                      {(a.status === 'APPROVED' || a.status === 'ACTIVE' || a.status === 'CLOSED') && (
                        <button
                          type="button"
                          onClick={() =>
                            downloadBlob(
                              `/reports/loans/applications/${a.id}/approval-letter`,
                              `${a.applicationNumber}-approval-letter.pdf`
                            )
                          }
                          className="px-3 py-1.5 rounded-lg bg-emerald-500/15 text-emerald-600 text-xs font-semibold"
                        >
                          Approval Letter
                        </button>
                      )}
                    </div>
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
