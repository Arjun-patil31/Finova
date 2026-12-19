import { useCallback, useEffect, useState } from 'react'
import toast from 'react-hot-toast'
import { AlertTriangle, CalendarClock, Eye, PlayCircle, X } from 'lucide-react'
import DashboardLayout from '../components/DashboardLayout'
import api, { extractErrorMessage } from '../lib/api'

function formatINR(value) {
  return new Intl.NumberFormat('en-IN', {
    style: 'currency',
    currency: 'INR',
    minimumFractionDigits: 2,
  }).format(Number(value || 0))
}

export default function OfficerRepaymentsPage() {
  const [tab, setTab] = useState('overdue') // 'overdue' | 'loans'
  const [overdueEmis, setOverdueEmis] = useState([])
  const [loans, setLoans] = useState([])
  const [statusFilter, setStatusFilter] = useState('')
  const [loading, setLoading] = useState(true)
  const [runningSweep, setRunningSweep] = useState(false)
  const [selectedLoan, setSelectedLoan] = useState(null)
  const [schedule, setSchedule] = useState([])

  const loadData = useCallback(async () => {
    setLoading(true)
    try {
      const q = statusFilter ? `status=${statusFilter}&` : ''
      const [ovRes, loansRes] = await Promise.all([
        api.get('/officer/overdue-emis'),
        api.get(`/officer/loans?${q}page=0&size=30`),
      ])
      setOverdueEmis(ovRes.data?.data || [])
      setLoans(loansRes.data?.data?.content || [])
    } catch (err) {
      toast.error(extractErrorMessage(err))
    } finally {
      setLoading(false)
    }
  }, [statusFilter])

  useEffect(() => {
    loadData()
  }, [loadData])

  const handleRunSweep = async () => {
    setRunningSweep(true)
    try {
      const res = await api.post('/officer/emi/run-sweep')
      const s = res.data?.data
      toast.success(
        `Sweep done: ${s.remindersTriggered} reminders, ${s.overdueMarked} overdue, ${s.autoDebitsSucceeded} auto-debits`
      )
      loadData()
    } catch (err) {
      toast.error(extractErrorMessage(err))
    } finally {
      setRunningSweep(false)
    }
  }

  const openSchedule = async (loan) => {
    try {
      const res = await api.get(`/officer/loans/${loan.id}/schedule`)
      setSelectedLoan(loan)
      setSchedule(res.data?.data || [])
    } catch (err) {
      toast.error(extractErrorMessage(err))
    }
  }

  return (
    <DashboardLayout
      title="Repayments & Overdue EMI Monitor"
      subtitle="Inspect active loan books, monitor overdue installments, and trigger scheduled EMI sweeps"
    >
      <div className="space-y-6">
        <div className="flex flex-wrap items-center justify-between gap-3">
          <div className="inline-flex p-1 rounded-2xl bg-slate-200/70 dark:bg-slate-800 gap-1">
            <button
              type="button"
              onClick={() => setTab('overdue')}
              className={`px-4 py-2 rounded-xl text-xs font-semibold inline-flex items-center gap-1.5 ${
                tab === 'overdue'
                  ? 'bg-white dark:bg-slate-900 text-navy-900 dark:text-white shadow-sm'
                  : 'text-slate-600 dark:text-slate-400'
              }`}
            >
              <AlertTriangle className="w-3.5 h-3.5 text-rose-500" /> Overdue EMIs ({overdueEmis.length})
            </button>
            <button
              type="button"
              onClick={() => setTab('loans')}
              className={`px-4 py-2 rounded-xl text-xs font-semibold inline-flex items-center gap-1.5 ${
                tab === 'loans'
                  ? 'bg-white dark:bg-slate-900 text-navy-900 dark:text-white shadow-sm'
                  : 'text-slate-600 dark:text-slate-400'
              }`}
            >
              <CalendarClock className="w-3.5 h-3.5 text-emerald-500" /> Loan Book ({loans.length})
            </button>
          </div>

          <button
            type="button"
            disabled={runningSweep}
            onClick={handleRunSweep}
            className="inline-flex items-center gap-1.5 px-4 py-2 rounded-xl bg-navy-900 dark:bg-emerald-500 text-white dark:text-navy-950 text-xs font-semibold"
          >
            <PlayCircle className="w-4 h-4" />
            {runningSweep ? 'Running Sweep...' : 'Run EMI Due/Overdue Sweep'}
          </button>
        </div>

        {tab === 'overdue' ? (
          <div className="bg-white dark:bg-slate-900 rounded-2xl border border-slate-200 dark:border-slate-800 shadow-card overflow-hidden">
            <div className="overflow-x-auto">
              <table className="w-full text-left text-xs sm:text-sm">
                <thead className="bg-slate-50 dark:bg-slate-800/50 text-slate-500 border-b border-slate-200 dark:border-slate-800">
                  <tr>
                    <th className="py-3 px-4 font-semibold">Loan #</th>
                    <th className="py-3 px-4 font-semibold">Installment</th>
                    <th className="py-3 px-4 font-semibold">Due Date</th>
                    <th className="py-3 px-4 font-semibold">EMI Amount</th>
                    <th className="py-3 px-4 font-semibold">Penalty</th>
                    <th className="py-3 px-4 font-semibold">Total Due</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-100 dark:divide-slate-800">
                  {loading ? (
                    <tr>
                      <td colSpan={6} className="py-10 text-center text-slate-400">Loading overdue EMIs...</td>
                    </tr>
                  ) : overdueEmis.length === 0 ? (
                    <tr>
                      <td colSpan={6} className="py-10 text-center text-slate-500">No overdue EMIs detected.</td>
                    </tr>
                  ) : (
                    overdueEmis.map((item) => (
                      <tr key={item.id}>
                        <td className="py-3 px-4 font-mono text-xs font-bold">{item.loanNumber}</td>
                        <td className="py-3 px-4">#{item.installmentNumber}</td>
                        <td className="py-3 px-4 text-rose-600 font-semibold">{item.dueDate}</td>
                        <td className="py-3 px-4">{formatINR(item.emiAmount)}</td>
                        <td className="py-3 px-4 text-rose-500 font-semibold">{formatINR(item.penaltyAmount)}</td>
                        <td className="py-3 px-4 font-bold">{formatINR(item.totalDueAmount)}</td>
                      </tr>
                    ))
                  )}
                </tbody>
              </table>
            </div>
          </div>
        ) : (
          <div className="bg-white dark:bg-slate-900 rounded-2xl border border-slate-200 dark:border-slate-800 shadow-card overflow-hidden">
            <div className="p-4 border-b border-slate-200 dark:border-slate-800 flex items-center justify-between">
              <span className="text-sm font-bold text-navy-900 dark:text-white">Disbursed Loans</span>
              <select
                value={statusFilter}
                onChange={(e) => setStatusFilter(e.target.value)}
                className="px-3 py-1.5 rounded-xl border border-slate-200 dark:border-slate-700 bg-transparent text-xs"
              >
                <option value="">All Statuses</option>
                <option value="ACTIVE">ACTIVE</option>
                <option value="CLOSED">CLOSED</option>
              </select>
            </div>
            <div className="overflow-x-auto">
              <table className="w-full text-left text-xs sm:text-sm">
                <thead className="bg-slate-50 dark:bg-slate-800/50 text-slate-500 border-b border-slate-200 dark:border-slate-800">
                  <tr>
                    <th className="py-3 px-4 font-semibold">Loan #</th>
                    <th className="py-3 px-4 font-semibold">Borrower</th>
                    <th className="py-3 px-4 font-semibold">Product</th>
                    <th className="py-3 px-4 font-semibold">Principal</th>
                    <th className="py-3 px-4 font-semibold">Outstanding</th>
                    <th className="py-3 px-4 font-semibold">Status</th>
                    <th className="py-3 px-4 font-semibold text-right">Schedule</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-100 dark:divide-slate-800">
                  {loans.map((l) => (
                    <tr key={l.id}>
                      <td className="py-3 px-4 font-mono text-xs font-bold">{l.loanNumber}</td>
                      <td className="py-3 px-4">{l.borrowerName}</td>
                      <td className="py-3 px-4 text-xs">{l.loanName}</td>
                      <td className="py-3 px-4 font-semibold">{formatINR(l.principalAmount)}</td>
                      <td className="py-3 px-4 font-bold">{formatINR(l.outstandingPrincipal)}</td>
                      <td className="py-3 px-4">
                        <span className="px-2 py-0.5 rounded-full bg-slate-100 dark:bg-slate-800 text-[11px] font-semibold">
                          {l.status}
                        </span>
                      </td>
                      <td className="py-3 px-4 text-right">
                        <button
                          type="button"
                          onClick={() => openSchedule(l)}
                          className="inline-flex items-center gap-1 text-xs font-semibold text-emerald-600 hover:underline"
                        >
                          <Eye className="w-3.5 h-3.5" /> Inspect
                        </button>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </div>
        )}
      </div>

      {selectedLoan && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-950/60 p-4">
          <div className="w-full max-w-3xl bg-white dark:bg-slate-900 rounded-3xl p-6 border border-slate-200 dark:border-slate-800 max-h-[85vh] overflow-y-auto space-y-4">
            <div className="flex items-center justify-between">
              <div>
                <h3 className="text-lg font-bold text-navy-900 dark:text-white">
                  {selectedLoan.loanNumber} — {selectedLoan.borrowerName}
                </h3>
                <p className="text-xs text-slate-500">
                  {selectedLoan.loanName} · EMI {formatINR(selectedLoan.monthlyEmi)} · Auto-debit:{' '}
                  {selectedLoan.autoDebitEnabled ? 'Enabled' : 'Disabled'}
                </p>
              </div>
              <button type="button" onClick={() => setSelectedLoan(null)}>
                <X className="w-5 h-5 text-slate-400" />
              </button>
            </div>
            <table className="w-full text-left text-xs">
              <thead className="bg-slate-50 dark:bg-slate-800/50 text-slate-500 border-b border-slate-200 dark:border-slate-800">
                <tr>
                  <th className="py-2.5 px-3">#</th>
                  <th className="py-2.5 px-3">Due</th>
                  <th className="py-2.5 px-3">EMI</th>
                  <th className="py-2.5 px-3">Principal</th>
                  <th className="py-2.5 px-3">Interest</th>
                  <th className="py-2.5 px-3">Penalty</th>
                  <th className="py-2.5 px-3">Status</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100 dark:divide-slate-800">
                {schedule.map((s) => (
                  <tr key={s.id}>
                    <td className="py-2 px-3 font-bold">#{s.installmentNumber}</td>
                    <td className="py-2 px-3">{s.dueDate}</td>
                    <td className="py-2 px-3">{formatINR(s.emiAmount)}</td>
                    <td className="py-2 px-3 text-emerald-600">{formatINR(s.principalComponent)}</td>
                    <td className="py-2 px-3 text-slate-500">{formatINR(s.interestComponent)}</td>
                    <td className="py-2 px-3 text-rose-500">{formatINR(s.penaltyAmount)}</td>
                    <td className="py-2 px-3 font-semibold">{s.status}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
      )}
    </DashboardLayout>
  )
}
