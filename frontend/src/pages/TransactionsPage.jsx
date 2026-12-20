import { useCallback, useEffect, useState } from 'react'
import toast from 'react-hot-toast'
import { BookOpen, Download, FileSpreadsheet, Search, X } from 'lucide-react'
import DashboardLayout from '../components/DashboardLayout'
import api, { extractErrorMessage } from '../lib/api'

function formatINR(value) {
  return new Intl.NumberFormat('en-IN', {
    style: 'currency',
    currency: 'INR',
    minimumFractionDigits: 2,
  }).format(Number(value || 0))
}

export default function TransactionsPage() {
  const [accounts, setAccounts] = useState([])
  const [transactions, setTransactions] = useState([])
  const [pageInfo, setPageInfo] = useState({ number: 0, totalPages: 0, totalElements: 0 })
  const [filters, setFilters] = useState({
    search: '',
    accountId: '',
    type: '',
    minAmount: '',
    maxAmount: '',
  })
  const [loading, setLoading] = useState(true)
  const [selectedTxn, setSelectedTxn] = useState(null)
  const [ledgerRows, setLedgerRows] = useState([])

  useEffect(() => {
    api.get('/accounts/me').then((res) => setAccounts(res.data?.data || [])).catch(() => {})
  }, [])

  const loadTransactions = useCallback(
    async (pageNum = 0) => {
      setLoading(true)
      try {
        const params = new URLSearchParams({ page: String(pageNum), size: '12' })
        if (filters.search.trim()) params.set('search', filters.search.trim())
        if (filters.accountId) params.set('accountId', filters.accountId)
        if (filters.type) params.set('type', filters.type)
        if (filters.minAmount) params.set('minAmount', filters.minAmount)
        if (filters.maxAmount) params.set('maxAmount', filters.maxAmount)

        const res = await api.get(`/transactions/me?${params.toString()}`)
        const pageData = res.data?.data
        setTransactions(pageData?.content || [])
        setPageInfo({
          number: pageData?.number || 0,
          totalPages: pageData?.totalPages || 0,
          totalElements: pageData?.totalElements || 0,
        })
      } catch (err) {
        toast.error(extractErrorMessage(err))
      } finally {
        setLoading(false)
      }
    },
    [filters]
  )

  useEffect(() => {
    loadTransactions(0)
  }, [loadTransactions])

  const openLedgerModal = async (txn) => {
    setSelectedTxn(txn)
    try {
      const res = await api.get(`/ledger/transactions/${txn.id}`)
      setLedgerRows(res.data?.data || [])
    } catch (err) {
      toast.error(extractErrorMessage(err))
    }
  }

  const downloadBlob = async (url, filename) => {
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

  return (
    <DashboardLayout
      title="Transaction History"
      subtitle="Search, filter, paginate, and inspect double-entry ledger records"
    >
      <div className="space-y-5">
        {/* Filters */}
        <div className="bg-white dark:bg-slate-900 rounded-2xl p-4 border border-slate-200 dark:border-slate-800 shadow-card grid sm:grid-cols-2 lg:grid-cols-5 gap-3">
          <div className="relative">
            <Search className="w-4 h-4 text-slate-400 absolute left-3 top-3" />
            <input
              value={filters.search}
              onChange={(e) => setFilters({ ...filters, search: e.target.value })}
              placeholder="Ref #, description..."
              className="w-full pl-9 pr-3 py-2 rounded-xl border border-slate-200 dark:border-slate-700 bg-transparent text-xs outline-none"
            />
          </div>
          <select
            value={filters.accountId}
            onChange={(e) => setFilters({ ...filters, accountId: e.target.value })}
            className="px-3 py-2 rounded-xl border border-slate-200 dark:border-slate-700 bg-white dark:bg-slate-950 text-xs"
          >
            <option value="">All Accounts</option>
            {accounts.map((a) => (
              <option key={a.id} value={a.id}>
                {a.accountType} · {a.accountNumber}
              </option>
            ))}
          </select>
          <select
            value={filters.type}
            onChange={(e) => setFilters({ ...filters, type: e.target.value })}
            className="px-3 py-2 rounded-xl border border-slate-200 dark:border-slate-700 bg-white dark:bg-slate-950 text-xs"
          >
            <option value="">All Types</option>
            <option value="DEPOSIT">DEPOSIT</option>
            <option value="WITHDRAWAL">WITHDRAWAL</option>
            <option value="TRANSFER">TRANSFER</option>
          </select>
          <input
            type="number"
            min="0"
            placeholder="Min amount"
            value={filters.minAmount}
            onChange={(e) => setFilters({ ...filters, minAmount: e.target.value })}
            className="px-3 py-2 rounded-xl border border-slate-200 dark:border-slate-700 bg-transparent text-xs"
          />
          <input
            type="number"
            min="0"
            placeholder="Max amount"
            value={filters.maxAmount}
            onChange={(e) => setFilters({ ...filters, maxAmount: e.target.value })}
            className="px-3 py-2 rounded-xl border border-slate-200 dark:border-slate-700 bg-transparent text-xs"
          />
        </div>

        {/* Export Action Bar */}
        <div className="flex justify-end gap-2">
          <button
            type="button"
            onClick={() => {
              const q = filters.accountId ? `?accountId=${filters.accountId}` : ''
              downloadBlob(`/reports/transactions/csv${q}`, 'finova-transactions.csv')
            }}
            className="inline-flex items-center gap-1.5 px-3.5 py-2 rounded-xl border border-slate-200 dark:border-slate-700 bg-white dark:bg-slate-900 text-xs font-semibold hover:bg-slate-50"
          >
            <FileSpreadsheet className="w-4 h-4 text-emerald-500" /> Export CSV
          </button>
          <button
            type="button"
            onClick={() => {
              const q = filters.accountId ? `?accountId=${filters.accountId}` : ''
              downloadBlob(`/reports/transactions/statement${q}`, 'finova-transaction-statement.pdf')
            }}
            className="inline-flex items-center gap-1.5 px-3.5 py-2 rounded-xl bg-navy-900 dark:bg-emerald-500 text-white dark:text-navy-950 text-xs font-semibold"
          >
            <Download className="w-4 h-4" /> Statement PDF
          </button>
        </div>

        {/* Table */}
        <div className="bg-white dark:bg-slate-900 rounded-2xl border border-slate-200 dark:border-slate-800 shadow-card overflow-hidden">
          <div className="overflow-x-auto">
            <table className="w-full text-left text-xs sm:text-sm">
              <thead className="bg-slate-50 dark:bg-slate-800/50 text-slate-500 border-b border-slate-200 dark:border-slate-800">
                <tr>
                  <th className="py-3 px-4 font-semibold">Reference</th>
                  <th className="py-3 px-4 font-semibold">Date</th>
                  <th className="py-3 px-4 font-semibold">Description</th>
                  <th className="py-3 px-4 font-semibold">Type</th>
                  <th className="py-3 px-4 font-semibold">Amount</th>
                  <th className="py-3 px-4 font-semibold text-right">Ledger</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100 dark:divide-slate-800">
                {loading ? (
                  <tr>
                    <td colSpan={6} className="py-10 text-center text-slate-400">
                      Loading transactions...
                    </td>
                  </tr>
                ) : transactions.length === 0 ? (
                  <tr>
                    <td colSpan={6} className="py-10 text-center text-slate-500">
                      No matching transactions found.
                    </td>
                  </tr>
                ) : (
                  transactions.map((t) => {
                    const isCredit = t.directionForUser === 'CREDIT'
                    return (
                      <tr key={t.id}>
                        <td className="py-3 px-4 font-mono text-xs text-navy-900 dark:text-white">
                          {t.referenceNumber}
                        </td>
                        <td className="py-3 px-4 text-xs text-slate-500">
                          {new Date(t.createdAt).toLocaleString()}
                        </td>
                        <td className="py-3 px-4">
                          <span className="font-medium text-navy-900 dark:text-white block">
                            {t.description || t.transactionType}
                          </span>
                          <span className="text-[11px] text-slate-400 font-mono">
                            {t.sourceAccountNumber} → {t.destinationAccountNumber}
                          </span>
                        </td>
                        <td className="py-3 px-4">
                          <span className="px-2 py-0.5 rounded-full bg-slate-100 dark:bg-slate-800 text-[11px] font-semibold">
                            {t.transactionType}
                          </span>
                        </td>
                        <td
                          className={`py-3 px-4 font-bold ${
                            isCredit ? 'text-emerald-600' : 'text-navy-900 dark:text-white'
                          }`}
                        >
                          {isCredit ? '+' : t.directionForUser === 'DEBIT' ? '-' : ''}
                          {formatINR(t.amount)}
                        </td>
                        <td className="py-3 px-4 text-right space-x-3">
                          <button
                            type="button"
                            onClick={() => downloadBlob(`/reports/transactions/${t.id}/receipt`, `${t.referenceNumber}-receipt.pdf`)}
                            className="inline-flex items-center gap-1 text-xs font-semibold text-navy-700 dark:text-slate-300 hover:underline"
                          >
                            <Download className="w-3.5 h-3.5" /> Receipt
                          </button>
                          <button
                            type="button"
                            onClick={() => openLedgerModal(t)}
                            className="inline-flex items-center gap-1 text-xs font-semibold text-emerald-600 hover:underline"
                          >
                            <BookOpen className="w-3.5 h-3.5" /> Entries
                          </button>
                        </td>
                      </tr>
                    )
                  })
                )}
              </tbody>
            </table>
          </div>

          {/* Pagination */}
          {pageInfo.totalPages > 1 && (
            <div className="p-4 border-t border-slate-100 dark:border-slate-800 flex items-center justify-between text-xs">
              <span className="text-slate-500">
                Page {pageInfo.number + 1} of {pageInfo.totalPages} ({pageInfo.totalElements} records)
              </span>
              <div className="flex gap-2">
                <button
                  type="button"
                  disabled={pageInfo.number === 0}
                  onClick={() => loadTransactions(pageInfo.number - 1)}
                  className="px-3 py-1.5 rounded-lg border border-slate-200 dark:border-slate-700 disabled:opacity-40"
                >
                  Previous
                </button>
                <button
                  type="button"
                  disabled={pageInfo.number + 1 >= pageInfo.totalPages}
                  onClick={() => loadTransactions(pageInfo.number + 1)}
                  className="px-3 py-1.5 rounded-lg border border-slate-200 dark:border-slate-700 disabled:opacity-40"
                >
                  Next
                </button>
              </div>
            </div>
          )}
        </div>
      </div>

      {/* Double-Entry Ledger Modal */}
      {selectedTxn && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-950/60 p-4">
          <div className="w-full max-w-xl bg-white dark:bg-slate-900 rounded-3xl p-6 border border-slate-200 dark:border-slate-800 space-y-4">
            <div className="flex items-center justify-between">
              <div>
                <h3 className="text-lg font-bold text-navy-900 dark:text-white">Transaction &amp; Ledger Details</h3>
                <p className="text-xs text-slate-500 font-mono">{selectedTxn.referenceNumber}</p>
              </div>
              <button type="button" onClick={() => setSelectedTxn(null)}>
                <X className="w-5 h-5 text-slate-400" />
              </button>
            </div>
            <div className="grid grid-cols-2 gap-2 text-xs bg-slate-50 dark:bg-slate-800/40 rounded-2xl p-3">
              <div><span className="text-slate-400">Status:</span> <strong>{selectedTxn.status}</strong></div>
              <div><span className="text-slate-400">Currency:</span> <strong>{selectedTxn.currency}</strong></div>
              <div><span className="text-slate-400">Type:</span> <strong>{selectedTxn.transactionType}</strong></div>
              <div><span className="text-slate-400">Amount:</span> <strong>{formatINR(selectedTxn.amount)}</strong></div>
              {selectedTxn.failureReason && (
                <div className="col-span-2 text-rose-600">Failure Reason: {selectedTxn.failureReason}</div>
              )}
            </div>
            <table className="w-full text-left text-xs sm:text-sm">
              <thead className="text-slate-500 border-b border-slate-200 dark:border-slate-800">
                <tr>
                  <th className="py-2">Account</th>
                  <th className="py-2">Entry</th>
                  <th className="py-2">Amount</th>
                  <th className="py-2">Balance After</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100 dark:divide-slate-800">
                {ledgerRows.map((row) => (
                  <tr key={row.id}>
                    <td className="py-2 font-mono text-xs">
                      {row.accountNumber}{' '}
                      {row.systemAccount && (
                        <span className="ml-1 px-1.5 py-0.5 rounded bg-slate-100 dark:bg-slate-800 text-[10px]">
                          SYSTEM
                        </span>
                      )}
                    </td>
                    <td className="py-2">
                      <span
                        className={`px-2 py-0.5 rounded-full text-[11px] font-semibold ${
                          row.entryType === 'CREDIT'
                            ? 'bg-emerald-500/10 text-emerald-600'
                            : 'bg-rose-500/10 text-rose-600'
                        }`}
                      >
                        {row.entryType}
                      </span>
                    </td>
                    <td className="py-2 font-semibold">{formatINR(row.amount)}</td>
                    <td className="py-2 font-mono">{formatINR(row.balanceAfter)}</td>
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
