import { useCallback, useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import toast from 'react-hot-toast'
import {
  AlertTriangle,
  CalendarClock,
  CheckCircle2,
  CreditCard,
  History,
  Landmark,
  RefreshCw,
  ShieldCheck,
  Sparkles,
  X,
} from 'lucide-react'
import DashboardLayout from '../components/DashboardLayout'
import api, { extractErrorMessage } from '../lib/api'

function formatINR(value) {
  return new Intl.NumberFormat('en-IN', {
    style: 'currency',
    currency: 'INR',
    minimumFractionDigits: 2,
  }).format(Number(value || 0))
}

function statusBadge(status) {
  if (status === 'PAID' || status === 'CLOSED') {
    return 'bg-emerald-500/15 text-emerald-600 dark:text-emerald-400'
  }
  if (status === 'OVERDUE') {
    return 'bg-rose-500/15 text-rose-600 dark:text-rose-400'
  }
  if (status === 'DUE') {
    return 'bg-amber-500/15 text-amber-600 dark:text-amber-400'
  }
  return 'bg-slate-100 dark:bg-slate-800 text-slate-600 dark:text-slate-300'
}

export default function RepaymentsPage() {
  const [loans, setLoans] = useState([])
  const [accounts, setAccounts] = useState([])
  const [payments, setPayments] = useState([])
  const [selectedLoanId, setSelectedLoanId] = useState('')
  const [schedule, setSchedule] = useState([])
  const [activeTab, setActiveTab] = useState('schedule') // 'schedule' | 'payments'
  const [loading, setLoading] = useState(true)
  const [scheduleLoading, setScheduleLoading] = useState(false)

  // Pay EMI form state
  const [payAccountId, setPayAccountId] = useState('')
  const [paying, setPaying] = useState(false)

  // Auto-debit update
  const [updatingAutoDebit, setUpdatingAutoDebit] = useState(false)

  // Early closure modal
  const [closureQuote, setClosureQuote] = useState(null)
  const [closureAccountId, setClosureAccountId] = useState('')
  const [closingLoan, setClosingLoan] = useState(false)

  const loadSchedule = useCallback(async (loanId) => {
    if (!loanId) {
      setSchedule([])
      return
    }
    setScheduleLoading(true)
    try {
      const res = await api.get(`/emi/loans/${loanId}/schedule`)
      setSchedule(res.data?.data || [])
    } catch (err) {
      toast.error(extractErrorMessage(err))
    } finally {
      setScheduleLoading(false)
    }
  }, [])

  const loadAll = useCallback(async () => {
    setLoading(true)
    try {
      const [loanRes, accRes, payRes] = await Promise.all([
        api.get('/emi/loans/me'),
        api.get('/accounts/me'),
        api.get('/emi/payments/me'),
      ])
      const loanList = loanRes.data?.data || []
      const activeAccs = (accRes.data?.data || []).filter((a) => a.status === 'ACTIVE')
      setLoans(loanList)
      setAccounts(activeAccs)
      setPayments(payRes.data?.data || [])

      const nextLoanId =
        loanList.find((l) => l.id === selectedLoanId)?.id ||
        loanList.find((l) => l.status === 'ACTIVE')?.id ||
        loanList[0]?.id ||
        ''
      setSelectedLoanId(nextLoanId)
      setPayAccountId((prev) => prev || activeAccs[0]?.id || '')
      setClosureAccountId((prev) => prev || activeAccs[0]?.id || '')
      if (nextLoanId) {
        await loadSchedule(nextLoanId)
      }
    } catch (err) {
      toast.error(extractErrorMessage(err, 'Failed to load loan repayments'))
    } finally {
      setLoading(false)
    }
  }, [loadSchedule, selectedLoanId])

  useEffect(() => {
    loadAll()
  }, [loadAll])

  const selectedLoan = loans.find((l) => l.id === selectedLoanId) || null
  const nextUnpaid = schedule.find((s) => s.status !== 'PAID') || null

  const handleSelectLoan = async (loanId) => {
    setSelectedLoanId(loanId)
    await loadSchedule(loanId)
  }

  const handlePayNextEmi = async (e) => {
    e.preventDefault()
    if (!selectedLoan || !nextUnpaid || !payAccountId) return
    setPaying(true)
    try {
      const idempotencyKey = `emi-${nextUnpaid.id}-${Date.now()}`
      await api.post(
        `/emi/loans/${selectedLoan.id}/pay`,
        { accountId: payAccountId, scheduleId: nextUnpaid.id, idempotencyKey },
        { headers: { 'Idempotency-Key': idempotencyKey } }
      )
      toast.success(`Paid EMI #${nextUnpaid.installmentNumber} successfully!`)
      await loadAll()
    } catch (err) {
      toast.error(extractErrorMessage(err))
    } finally {
      setPaying(false)
    }
  }

  const handleToggleAutoDebit = async () => {
    if (!selectedLoan) return
    setUpdatingAutoDebit(true)
    try {
      const nextEnabled = !selectedLoan.autoDebitEnabled
      await api.patch(`/emi/loans/${selectedLoan.id}/auto-debit`, {
        enabled: nextEnabled,
        repaymentAccountId: payAccountId || selectedLoan.repaymentAccountId,
      })
      toast.success(`Automatic EMI deduction ${nextEnabled ? 'enabled' : 'disabled'}`)
      await loadAll()
    } catch (err) {
      toast.error(extractErrorMessage(err))
    } finally {
      setUpdatingAutoDebit(false)
    }
  }

  const openEarlyClosure = async () => {
    if (!selectedLoan) return
    try {
      const res = await api.get(`/emi/loans/${selectedLoan.id}/early-closure-quote`)
      setClosureQuote(res.data?.data)
      setClosureAccountId(payAccountId || accounts[0]?.id || '')
    } catch (err) {
      toast.error(extractErrorMessage(err))
    }
  }

  const handleEarlyClose = async () => {
    if (!closureQuote || !closureAccountId) return
    setClosingLoan(true)
    try {
      const idempotencyKey = `close-${closureQuote.loanId}-${Date.now()}`
      await api.post(
        `/emi/loans/${closureQuote.loanId}/early-close`,
        { accountId: closureAccountId, idempotencyKey },
        { headers: { 'Idempotency-Key': idempotencyKey } }
      )
      toast.success('Loan settled and closed early!')
      setClosureQuote(null)
      await loadAll()
    } catch (err) {
      toast.error(extractErrorMessage(err))
    } finally {
      setClosingLoan(false)
    }
  }

  return (
    <DashboardLayout
      title="Loan Repayments & EMI Schedules"
      subtitle="Track active loans, pay monthly EMIs, manage auto-debit consent, and view amortization schedules"
    >
      <div className="space-y-6">
        {loading ? (
          <div className="h-44 rounded-3xl bg-slate-200/70 dark:bg-slate-800 animate-pulse" />
        ) : loans.length === 0 ? (
          <div className="bg-white dark:bg-slate-900 rounded-3xl p-10 border border-slate-200 dark:border-slate-800 text-center space-y-3 shadow-card">
            <Landmark className="w-10 h-10 text-slate-300 mx-auto" />
            <h2 className="text-lg font-bold text-navy-900 dark:text-white">No Disbursed Loans Yet</h2>
            <p className="text-sm text-slate-500 max-w-md mx-auto">
              Once a loan application is approved and disbursed by a Loan Officer, your EMI schedule and repayment controls will appear here.
            </p>
            <Link
              to="/dashboard/loans"
              className="inline-flex items-center gap-2 px-5 py-2.5 rounded-xl bg-navy-900 dark:bg-emerald-500 text-white dark:text-navy-950 text-xs font-semibold"
            >
              Browse &amp; Apply for Loans
            </Link>
          </div>
        ) : (
          <>
            {/* Loan Selector Strip */}
            <div className="grid md:grid-cols-2 lg:grid-cols-3 gap-4">
              {loans.map((loan) => {
                const selected = loan.id === selectedLoanId
                const progress = Number(loan.principalAmount) > 0
                  ? Math.min(100, Math.round((Number(loan.totalPrincipalPaid) / Number(loan.principalAmount)) * 100))
                  : 0
                return (
                  <button
                    key={loan.id}
                    type="button"
                    onClick={() => handleSelectLoan(loan.id)}
                    className={`text-left rounded-2xl p-5 border transition shadow-card ${
                      selected
                        ? 'bg-navy-900 text-white border-navy-900 dark:border-emerald-500'
                        : 'bg-white dark:bg-slate-900 border-slate-200 dark:border-slate-800'
                    }`}
                  >
                    <div className="flex items-center justify-between gap-2">
                      <span className="font-mono text-xs font-bold opacity-80">{loan.loanNumber}</span>
                      <span className={`px-2 py-0.5 rounded-full text-[11px] font-semibold ${selected ? 'bg-white/15 text-white' : statusBadge(loan.status)}`}>
                        {loan.status}
                      </span>
                    </div>
                    <p className="mt-2 font-bold text-base">{loan.loanName}</p>
                    <div className="mt-3 flex items-baseline justify-between text-xs">
                      <span className={selected ? 'text-slate-300' : 'text-slate-500'}>Outstanding</span>
                      <span className="text-lg font-extrabold">{formatINR(loan.outstandingPrincipal)}</span>
                    </div>
                    <div className="mt-3 h-1.5 rounded-full bg-slate-200/40 overflow-hidden">
                      <div className="h-full bg-emerald-500 rounded-full" style={{ width: `${progress}%` }} />
                    </div>
                    <div className={`mt-2 flex justify-between text-[11px] ${selected ? 'text-slate-300' : 'text-slate-500'}`}>
                      <span>EMI: {formatINR(loan.monthlyEmi)}/mo</span>
                      <span>{progress}% principal repaid</span>
                    </div>
                  </button>
                )
              })}
            </div>

            {selectedLoan && (
              <div className="grid lg:grid-cols-12 gap-6">
                {/* Left: Loan Summary & Repayment Action Card */}
                <div className="lg:col-span-4 space-y-4">
                  <div className="bg-white dark:bg-slate-900 rounded-3xl p-6 border border-slate-200 dark:border-slate-800 shadow-card space-y-4">
                    <div className="flex items-center justify-between">
                      <h3 className="text-base font-bold text-navy-900 dark:text-white">Loan Controls</h3>
                      <span className={`px-2.5 py-0.5 rounded-full text-xs font-semibold ${statusBadge(selectedLoan.status)}`}>
                        {selectedLoan.status}
                      </span>
                    </div>

                    <div className="grid grid-cols-2 gap-3 text-xs bg-slate-50 dark:bg-slate-800/40 rounded-2xl p-4">
                      <div>
                        <span className="text-slate-400 block">Sanctioned</span>
                        <strong>{formatINR(selectedLoan.principalAmount)}</strong>
                      </div>
                      <div>
                        <span className="text-slate-400 block">Rate / Tenure</span>
                        <strong>{selectedLoan.annualInterestRate}% · {selectedLoan.tenureMonths}m</strong>
                      </div>
                      <div>
                        <span className="text-slate-400 block">Principal Paid</span>
                        <strong className="text-emerald-600">{formatINR(selectedLoan.totalPrincipalPaid)}</strong>
                      </div>
                      <div>
                        <span className="text-slate-400 block">Interest Paid</span>
                        <strong>{formatINR(selectedLoan.totalInterestPaid)}</strong>
                      </div>
                      <div>
                        <span className="text-slate-400 block">Penalty Paid</span>
                        <strong>{formatINR(selectedLoan.totalPenaltyPaid)}</strong>
                      </div>
                      <div>
                        <span className="text-slate-400 block">Next Due</span>
                        <strong>{selectedLoan.nextDueDate || 'Settled'}</strong>
                      </div>
                    </div>

                    {selectedLoan.status === 'ACTIVE' ? (
                      <>
                        {nextUnpaid && (
                          <form onSubmit={handlePayNextEmi} className="space-y-3 pt-2 border-t border-slate-100 dark:border-slate-800">
                            <div className="flex items-center justify-between">
                              <span className="text-xs font-bold text-navy-900 dark:text-white">
                                Pay Installment #{nextUnpaid.installmentNumber}
                              </span>
                              <span className={`px-2 py-0.5 rounded-full text-[10px] font-bold ${statusBadge(nextUnpaid.status)}`}>
                                {nextUnpaid.status}
                              </span>
                            </div>

                            {Number(nextUnpaid.penaltyAmount) > 0 && (
                              <div className="p-2.5 rounded-xl bg-rose-500/10 text-rose-600 text-xs flex items-center gap-2">
                                <AlertTriangle className="w-4 h-4 shrink-0" />
                                <span>
                                  Includes simulated overdue penalty of {formatINR(nextUnpaid.penaltyAmount)}.
                                </span>
                              </div>
                            )}

                            <div>
                              <label className="text-xs text-slate-500 block mb-1">Debit Bank Account</label>
                              <select
                                value={payAccountId}
                                onChange={(e) => setPayAccountId(e.target.value)}
                                className="w-full px-3 py-2 rounded-xl border border-slate-200 dark:border-slate-700 bg-transparent text-xs"
                                required
                              >
                                {accounts.map((acc) => (
                                  <option key={acc.id} value={acc.id}>
                                    {acc.accountType} · {acc.accountNumber} ({formatINR(acc.balance)})
                                  </option>
                                ))}
                              </select>
                            </div>

                            <button
                              type="submit"
                              disabled={paying || accounts.length === 0}
                              className="w-full py-2.5 rounded-xl bg-emerald-500 hover:bg-emerald-600 text-navy-950 font-bold text-xs transition"
                            >
                              {paying
                                ? 'Processing Payment...'
                                : `Pay ${formatINR(nextUnpaid.totalDueAmount)} Now`}
                            </button>
                          </form>
                        )}

                        <div className="pt-3 border-t border-slate-100 dark:border-slate-800 space-y-3">
                          <div className="flex items-center justify-between gap-2">
                            <div>
                              <p className="text-xs font-bold text-navy-900 dark:text-white">Automatic EMI Deduction</p>
                              <p className="text-[11px] text-slate-500">
                                {selectedLoan.autoDebitEnabled
                                  ? `Active on ${selectedLoan.repaymentAccountNumber}`
                                  : 'Disabled — manual EMI payment'}
                              </p>
                            </div>
                            <button
                              type="button"
                              disabled={updatingAutoDebit}
                              onClick={handleToggleAutoDebit}
                              className={`px-3 py-1.5 rounded-xl text-xs font-semibold transition ${
                                selectedLoan.autoDebitEnabled
                                  ? 'bg-emerald-500/15 text-emerald-600'
                                  : 'bg-slate-100 dark:bg-slate-800 text-slate-700 dark:text-slate-300'
                              }`}
                            >
                              {selectedLoan.autoDebitEnabled ? 'Enabled (Turn Off)' : 'Enable Consent'}
                            </button>
                          </div>

                          <button
                            type="button"
                            onClick={openEarlyClosure}
                            className="w-full py-2.5 rounded-xl border border-navy-900/20 dark:border-slate-700 text-xs font-semibold text-navy-900 dark:text-white hover:bg-slate-50 dark:hover:bg-slate-800 transition inline-flex items-center justify-center gap-1.5"
                          >
                            <Sparkles className="w-3.5 h-3.5 text-emerald-500" /> Early Loan Closure Quote
                          </button>
                        </div>
                      </>
                    ) : (
                      <div className="p-4 rounded-2xl bg-emerald-500/10 text-emerald-700 dark:text-emerald-300 text-xs flex items-center gap-2">
                        <CheckCircle2 className="w-5 h-5 shrink-0" />
                        <span>
                          Loan closed via <strong>{selectedLoan.closureType || 'NORMAL'}</strong> on{' '}
                          {selectedLoan.closedAt ? new Date(selectedLoan.closedAt).toLocaleDateString() : ''}.
                        </span>
                      </div>
                    )}
                  </div>
                </div>

                {/* Right: Amortization Schedule & Payment History Tabs */}
                <div className="lg:col-span-8 bg-white dark:bg-slate-900 rounded-3xl border border-slate-200 dark:border-slate-800 shadow-card overflow-hidden">
                  <div className="p-5 border-b border-slate-200 dark:border-slate-800 flex flex-wrap items-center justify-between gap-3">
                    <div className="inline-flex p-1 rounded-xl bg-slate-100 dark:bg-slate-800 gap-1">
                      <button
                        type="button"
                        onClick={() => setActiveTab('schedule')}
                        className={`px-3.5 py-1.5 rounded-lg text-xs font-semibold inline-flex items-center gap-1.5 ${
                          activeTab === 'schedule'
                            ? 'bg-white dark:bg-slate-900 text-navy-900 dark:text-white shadow-sm'
                            : 'text-slate-500'
                        }`}
                      >
                        <CalendarClock className="w-3.5 h-3.5" /> Amortization ({schedule.length})
                      </button>
                      <button
                        type="button"
                        onClick={() => setActiveTab('payments')}
                        className={`px-3.5 py-1.5 rounded-lg text-xs font-semibold inline-flex items-center gap-1.5 ${
                          activeTab === 'payments'
                            ? 'bg-white dark:bg-slate-900 text-navy-900 dark:text-white shadow-sm'
                            : 'text-slate-500'
                        }`}
                      >
                        <History className="w-3.5 h-3.5" /> Payment History ({payments.length})
                      </button>
                    </div>
                    <button
                      type="button"
                      onClick={loadAll}
                      className="text-xs font-semibold text-emerald-600 inline-flex items-center gap-1 hover:underline"
                    >
                      <RefreshCw className="w-3.5 h-3.5" /> Refresh
                    </button>
                  </div>

                  {activeTab === 'schedule' ? (
                    <div className="overflow-x-auto max-h-[540px]">
                      <table className="w-full text-left text-xs">
                        <thead className="bg-slate-50 dark:bg-slate-800/50 text-slate-500 border-b border-slate-200 dark:border-slate-800 sticky top-0">
                          <tr>
                            <th className="py-3 px-3.5 font-semibold">#</th>
                            <th className="py-3 px-3.5 font-semibold">Due Date</th>
                            <th className="py-3 px-3.5 font-semibold">EMI</th>
                            <th className="py-3 px-3.5 font-semibold">Principal</th>
                            <th className="py-3 px-3.5 font-semibold">Interest</th>
                            <th className="py-3 px-3.5 font-semibold">Penalty</th>
                            <th className="py-3 px-3.5 font-semibold">Closing Bal</th>
                            <th className="py-3 px-3.5 font-semibold">Status</th>
                          </tr>
                        </thead>
                        <tbody className="divide-y divide-slate-100 dark:divide-slate-800">
                          {scheduleLoading ? (
                            <tr>
                              <td colSpan={8} className="py-10 text-center text-slate-400">
                                Loading schedule...
                              </td>
                            </tr>
                          ) : (
                            schedule.map((item) => (
                              <tr key={item.id}>
                                <td className="py-2.5 px-3.5 font-bold">#{item.installmentNumber}</td>
                                <td className="py-2.5 px-3.5">{item.dueDate}</td>
                                <td className="py-2.5 px-3.5 font-semibold">{formatINR(item.emiAmount)}</td>
                                <td className="py-2.5 px-3.5 text-emerald-600">{formatINR(item.principalComponent)}</td>
                                <td className="py-2.5 px-3.5 text-slate-500">{formatINR(item.interestComponent)}</td>
                                <td className="py-2.5 px-3.5 text-rose-500">
                                  {Number(item.penaltyAmount) > 0 ? formatINR(item.penaltyAmount) : '—'}
                                </td>
                                <td className="py-2.5 px-3.5 font-medium">{formatINR(item.closingPrincipal)}</td>
                                <td className="py-2.5 px-3.5">
                                  <span className={`px-2 py-0.5 rounded-full text-[10px] font-bold ${statusBadge(item.status)}`}>
                                    {item.status}
                                  </span>
                                </td>
                              </tr>
                            ))
                          )}
                        </tbody>
                      </table>
                    </div>
                  ) : (
                    <div className="overflow-x-auto max-h-[540px]">
                      <table className="w-full text-left text-xs">
                        <thead className="bg-slate-50 dark:bg-slate-800/50 text-slate-500 border-b border-slate-200 dark:border-slate-800">
                          <tr>
                            <th className="py-3 px-4 font-semibold">Payment Ref</th>
                            <th className="py-3 px-4 font-semibold">Loan #</th>
                            <th className="py-3 px-4 font-semibold">Mode</th>
                            <th className="py-3 px-4 font-semibold">Principal / Interest</th>
                            <th className="py-3 px-4 font-semibold">Total Paid</th>
                            <th className="py-3 px-4 font-semibold">Date</th>
                          </tr>
                        </thead>
                        <tbody className="divide-y divide-slate-100 dark:divide-slate-800">
                          {payments.length === 0 ? (
                            <tr>
                              <td colSpan={6} className="py-10 text-center text-slate-400">
                                No repayments recorded yet.
                              </td>
                            </tr>
                          ) : (
                            payments.map((p) => (
                              <tr key={p.id}>
                                <td className="py-3 px-4">
                                  <span className="font-mono font-bold block">{p.paymentReference}</span>
                                  <span className="text-[10px] text-slate-400">{p.transactionReference}</span>
                                </td>
                                <td className="py-3 px-4 font-mono">{p.loanNumber}</td>
                                <td className="py-3 px-4">
                                  <span className="px-2 py-0.5 rounded-full bg-slate-100 dark:bg-slate-800 text-[10px] font-semibold">
                                    {p.paymentMode}
                                  </span>
                                </td>
                                <td className="py-3 px-4 text-slate-500">
                                  P: {formatINR(p.principalPaid)} · I: {formatINR(p.interestPaid)}
                                  {Number(p.penaltyPaid) > 0 && ` · Pen: ${formatINR(p.penaltyPaid)}`}
                                </td>
                                <td className="py-3 px-4 font-bold text-emerald-600">{formatINR(p.totalPaid)}</td>
                                <td className="py-3 px-4 text-slate-500">{new Date(p.paidAt).toLocaleString()}</td>
                              </tr>
                            ))
                          )}
                        </tbody>
                      </table>
                    </div>
                  )}
                </div>
              </div>
            )}
          </>
        )}
      </div>

      {/* Early Loan Closure Modal */}
      {closureQuote && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-950/60 p-4">
          <div className="w-full max-w-md bg-white dark:bg-slate-900 rounded-3xl p-6 border border-slate-200 dark:border-slate-800 space-y-4">
            <div className="flex items-center justify-between">
              <h3 className="text-lg font-bold text-navy-900 dark:text-white flex items-center gap-2">
                <ShieldCheck className="w-5 h-5 text-emerald-500" /> Early Loan Closure
              </h3>
              <button type="button" onClick={() => setClosureQuote(null)}>
                <X className="w-5 h-5 text-slate-400" />
              </button>
            </div>
            <p className="text-xs text-slate-500">
              Settle loan <strong>{closureQuote.loanNumber}</strong> ({closureQuote.remainingInstallments} remaining installments) in full.
            </p>

            <div className="space-y-2 text-xs bg-slate-50 dark:bg-slate-800/50 rounded-2xl p-4">
              <div className="flex justify-between"><span>Outstanding Principal</span><strong>{formatINR(closureQuote.outstandingPrincipal)}</strong></div>
              <div className="flex justify-between"><span>Due / Overdue Interest</span><strong>{formatINR(closureQuote.dueInterest)}</strong></div>
              <div className="flex justify-between"><span>Unpaid Penalties</span><strong>{formatINR(closureQuote.unpaidPenalties)}</strong></div>
              <div className="flex justify-between"><span>Pre-closure Fee</span><strong>{formatINR(closureQuote.preclosureFee)}</strong></div>
              <div className="flex justify-between text-emerald-600 pt-1 border-t border-slate-200 dark:border-slate-700">
                <span>Future Interest Saved</span>
                <strong>{formatINR(closureQuote.futureInterestSaved)}</strong>
              </div>
              <div className="flex justify-between text-sm font-extrabold text-navy-900 dark:text-white pt-2 border-t border-slate-200 dark:border-slate-700">
                <span>Total Settlement Payable</span>
                <span>{formatINR(closureQuote.totalPayable)}</span>
              </div>
            </div>

            <div>
              <label className="text-xs text-slate-500 block mb-1">Settlement Account</label>
              <select
                value={closureAccountId}
                onChange={(e) => setClosureAccountId(e.target.value)}
                className="w-full px-3 py-2 rounded-xl border border-slate-200 dark:border-slate-700 bg-transparent text-xs"
              >
                {accounts.map((acc) => (
                  <option key={acc.id} value={acc.id}>
                    {acc.accountType} · {acc.accountNumber} ({formatINR(acc.balance)})
                  </option>
                ))}
              </select>
            </div>

            <div className="flex gap-2">
              <button
                type="button"
                onClick={() => setClosureQuote(null)}
                className="flex-1 py-2.5 rounded-xl border border-slate-200 dark:border-slate-700 text-xs font-semibold"
              >
                Cancel
              </button>
              <button
                type="button"
                disabled={closingLoan}
                onClick={handleEarlyClose}
                className="flex-1 py-2.5 rounded-xl bg-navy-900 dark:bg-emerald-500 text-white dark:text-navy-950 text-xs font-bold"
              >
                {closingLoan ? 'Settling...' : 'Confirm & Close Loan'}
              </button>
            </div>
          </div>
        </div>
      )}
    </DashboardLayout>
  )
}
