import { useCallback, useEffect, useState } from 'react'
import toast from 'react-hot-toast'
import {
  AlertTriangle,
  ArrowDownCircle,
  ArrowUpCircle,
  BookOpen,
  Plus,
  SlidersHorizontal,
  Trash2,
  Wallet,
  X,
} from 'lucide-react'
import DashboardLayout from '../components/DashboardLayout'
import { useAuth } from '../context/AuthContext'
import api, { extractErrorMessage } from '../lib/api'

function formatINR(value) {
  return new Intl.NumberFormat('en-IN', {
    style: 'currency',
    currency: 'INR',
    minimumFractionDigits: 2,
  }).format(Number(value || 0))
}

export default function AccountsPage() {
  const { user } = useAuth()
  const [accounts, setAccounts] = useState([])
  const [loading, setLoading] = useState(true)
  const [createOpen, setCreateOpen] = useState(false)
  const [createForm, setCreateForm] = useState({ accountType: 'SAVINGS', dailyTransferLimit: '100000' })
  const [fundModal, setFundModal] = useState(null) // { mode: 'deposit' | 'withdraw', account }
  const [fundForm, setFundForm] = useState({ amount: '', description: '', category: 'DEPOSIT' })
  const [limitModal, setLimitModal] = useState(null)
  const [limitValue, setLimitValue] = useState('')
  const [ledgerAccount, setLedgerAccount] = useState(null)
  const [ledgerEntries, setLedgerEntries] = useState([])

  const loadAccounts = useCallback(async () => {
    setLoading(true)
    try {
      const res = await api.get('/accounts/me')
      setAccounts(res.data?.data || [])
    } catch (err) {
      toast.error(extractErrorMessage(err))
    } finally {
      setLoading(false)
    }
  }, [])

  useEffect(() => {
    loadAccounts()
  }, [loadAccounts])

  const handleCreateAccount = async (e) => {
    e.preventDefault()
    try {
      await api.post('/accounts', {
        accountType: createForm.accountType,
        dailyTransferLimit: Number(createForm.dailyTransferLimit),
      })
      toast.success('Bank account opened successfully')
      setCreateOpen(false)
      loadAccounts()
    } catch (err) {
      toast.error(extractErrorMessage(err))
    }
  }

  const handleFundSubmit = async (e) => {
    e.preventDefault()
    const { mode, account } = fundModal
    const endpoint = mode === 'deposit' ? `/accounts/${account.id}/deposit` : `/accounts/${account.id}/withdraw`
    try {
      await api.post(
        endpoint,
        {
          amount: Number(fundForm.amount),
          description: fundForm.description,
          category: fundForm.category,
        },
        { headers: { 'Idempotency-Key': crypto.randomUUID() } }
      )
      toast.success(mode === 'deposit' ? 'Simulated demo funds credited!' : 'Simulated demo withdrawal processed!')
      setFundModal(null)
      setFundForm({ amount: '', description: '', category: 'DEPOSIT' })
      loadAccounts()
    } catch (err) {
      toast.error(extractErrorMessage(err))
    }
  }

  const handleUpdateLimit = async (e) => {
    e.preventDefault()
    try {
      await api.patch(`/accounts/${limitModal.id}/limit`, {
        dailyTransferLimit: Number(limitValue),
      })
      toast.success('Daily transfer limit updated')
      setLimitModal(null)
      loadAccounts()
    } catch (err) {
      toast.error(extractErrorMessage(err))
    }
  }

  const handleCloseAccount = async (account) => {
    if (!window.confirm(`Close ${account.accountType} account ${account.accountNumber}? Balance must be zero.`)) {
      return
    }
    try {
      await api.post(`/accounts/${account.id}/close`)
      toast.success('Account closed')
      loadAccounts()
    } catch (err) {
      toast.error(extractErrorMessage(err))
    }
  }

  const openLedger = async (account) => {
    setLedgerAccount(account)
    try {
      const res = await api.get(`/ledger/accounts/${account.id}?page=0&size=20`)
      setLedgerEntries(res.data?.data?.content || [])
    } catch (err) {
      toast.error(extractErrorMessage(err))
    }
  }

  return (
    <DashboardLayout
      title="My Bank Accounts"
      subtitle="Open simulated Savings & Current accounts, manage daily limits, and add/withdraw demo funds"
    >
      <div className="space-y-6">
        {user?.kycStatus !== 'VERIFIED' && (
          <div className="rounded-2xl bg-amber-50 dark:bg-amber-950/30 border border-amber-200 dark:border-amber-800 p-4 flex items-center gap-3 text-sm text-amber-800 dark:text-amber-200">
            <AlertTriangle className="w-5 h-5 shrink-0" />
            <span>
              Your KYC status is <strong>{user?.kycStatus}</strong>. Opening new bank accounts requires KYC approval.
            </span>
          </div>
        )}

        <div className="flex items-center justify-between">
          <h2 className="text-base font-bold text-navy-900 dark:text-white">
            Your Accounts ({accounts.length})
          </h2>
          <button
            type="button"
            onClick={() => setCreateOpen(true)}
            className="inline-flex items-center gap-2 px-4 py-2.5 rounded-xl bg-navy-900 dark:bg-emerald-500 text-white dark:text-navy-950 text-xs font-semibold"
          >
            <Plus className="w-4 h-4" /> Open New Account
          </button>
        </div>

        {loading ? (
          <div className="grid md:grid-cols-2 gap-5">
            <div className="h-52 rounded-3xl bg-slate-200/70 dark:bg-slate-800 animate-pulse" />
            <div className="h-52 rounded-3xl bg-slate-200/70 dark:bg-slate-800 animate-pulse" />
          </div>
        ) : accounts.length === 0 ? (
          <div className="bg-white dark:bg-slate-900 rounded-3xl border border-slate-200 dark:border-slate-800 p-12 text-center space-y-3">
            <Wallet className="w-10 h-10 text-slate-300 mx-auto" />
            <h3 className="text-lg font-bold text-navy-900 dark:text-white">No Bank Accounts Found</h3>
            <p className="text-sm text-slate-500">Open a simulated Savings or Current account to start transacting.</p>
          </div>
        ) : (
          <div className="grid md:grid-cols-2 gap-5">
            {accounts.map((acc) => {
              const isActive = acc.status === 'ACTIVE'
              return (
                <div
                  key={acc.id}
                  className="bg-white dark:bg-slate-900 rounded-3xl border border-slate-200 dark:border-slate-800 p-6 shadow-card flex flex-col justify-between space-y-5"
                >
                  <div>
                    <div className="flex items-center justify-between">
                      <span className="text-xs font-bold uppercase tracking-wider text-emerald-600">
                        {acc.accountType} ACCOUNT
                      </span>
                      <span
                        className={`px-2.5 py-0.5 rounded-full text-xs font-semibold ${
                          isActive
                            ? 'bg-emerald-500/10 text-emerald-600'
                            : acc.status === 'FROZEN'
                            ? 'bg-rose-500/10 text-rose-600'
                            : 'bg-slate-200 dark:bg-slate-800 text-slate-600 dark:text-slate-300'
                        }`}
                      >
                        {acc.status}
                      </span>
                    </div>

                    <p className="mt-3 text-3xl font-extrabold text-navy-900 dark:text-white">
                      {formatINR(acc.balance)}
                    </p>

                    <div className="mt-4 grid grid-cols-2 gap-3 text-xs bg-slate-50 dark:bg-slate-800/50 rounded-2xl p-3.5">
                      <div>
                        <span className="text-slate-400 block">Account Number</span>
                        <span className="font-mono font-semibold text-navy-900 dark:text-white">
                          {acc.accountNumber}
                        </span>
                      </div>
                      <div>
                        <span className="text-slate-400 block">Simulated IFSC</span>
                        <span className="font-mono font-semibold text-navy-900 dark:text-white">{acc.ifscCode}</span>
                      </div>
                      <div>
                        <span className="text-slate-400 block">Daily Transfer Limit</span>
                        <span className="font-semibold text-navy-900 dark:text-white">
                          {formatINR(acc.dailyTransferLimit)}
                        </span>
                      </div>
                      <div>
                        <span className="text-slate-400 block">Currency</span>
                        <span className="font-semibold text-navy-900 dark:text-white">{acc.currency}</span>
                      </div>
                    </div>
                  </div>

                  <div className="flex flex-wrap gap-2 pt-2 border-t border-slate-100 dark:border-slate-800">
                    <button
                      type="button"
                      disabled={!isActive}
                      onClick={() => {
                        setFundModal({ mode: 'deposit', account: acc })
                        setFundForm({ amount: '5000', description: 'Demo Cash Deposit', category: 'DEPOSIT' })
                      }}
                      className="inline-flex items-center gap-1.5 px-3 py-2 rounded-xl bg-emerald-500 hover:bg-emerald-600 text-navy-950 text-xs font-semibold disabled:opacity-40"
                    >
                      <ArrowDownCircle className="w-3.5 h-3.5" /> Add Demo Funds
                    </button>
                    <button
                      type="button"
                      disabled={!isActive}
                      onClick={() => {
                        setFundModal({ mode: 'withdraw', account: acc })
                        setFundForm({ amount: '1000', description: 'Demo ATM Withdrawal', category: 'WITHDRAWAL' })
                      }}
                      className="inline-flex items-center gap-1.5 px-3 py-2 rounded-xl bg-slate-100 dark:bg-slate-800 text-navy-900 dark:text-white text-xs font-semibold disabled:opacity-40"
                    >
                      <ArrowUpCircle className="w-3.5 h-3.5" /> Withdraw
                    </button>
                    <button
                      type="button"
                      onClick={() => openLedger(acc)}
                      className="inline-flex items-center gap-1.5 px-3 py-2 rounded-xl border border-slate-200 dark:border-slate-700 text-xs font-semibold text-slate-700 dark:text-slate-200"
                    >
                      <BookOpen className="w-3.5 h-3.5" /> Ledger
                    </button>
                    {isActive && (
                      <>
                        <button
                          type="button"
                          onClick={() => {
                            setLimitModal(acc)
                            setLimitValue(String(acc.dailyTransferLimit))
                          }}
                          className="inline-flex items-center gap-1.5 px-3 py-2 rounded-xl border border-slate-200 dark:border-slate-700 text-xs font-semibold text-slate-700 dark:text-slate-200"
                        >
                          <SlidersHorizontal className="w-3.5 h-3.5" /> Limit
                        </button>
                        <button
                          type="button"
                          onClick={() => handleCloseAccount(acc)}
                          className="inline-flex items-center gap-1.5 px-3 py-2 rounded-xl text-rose-600 hover:bg-rose-50 dark:hover:bg-rose-950/30 text-xs font-semibold"
                        >
                          <Trash2 className="w-3.5 h-3.5" /> Close
                        </button>
                      </>
                    )}
                  </div>
                </div>
              )
            })}
          </div>
        )}
      </div>

      {/* Open Account Modal */}
      {createOpen && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-950/60 p-4">
          <div className="w-full max-w-md bg-white dark:bg-slate-900 rounded-3xl p-6 border border-slate-200 dark:border-slate-800 space-y-4">
            <div className="flex items-center justify-between">
              <h3 className="text-lg font-bold text-navy-900 dark:text-white">Open Bank Account</h3>
              <button type="button" onClick={() => setCreateOpen(false)}>
                <X className="w-5 h-5 text-slate-400" />
              </button>
            </div>
            <form onSubmit={handleCreateAccount} className="space-y-4">
              <div>
                <label className="block text-xs font-medium text-slate-500 mb-1">Account Type</label>
                <select
                  value={createForm.accountType}
                  onChange={(e) => setCreateForm({ ...createForm, accountType: e.target.value })}
                  className="w-full px-3.5 py-2.5 rounded-xl border border-slate-200 dark:border-slate-700 bg-white dark:bg-slate-950 text-sm"
                >
                  <option value="SAVINGS">SAVINGS Account</option>
                  <option value="CURRENT">CURRENT Account</option>
                </select>
              </div>
              <div>
                <label className="block text-xs font-medium text-slate-500 mb-1">Daily Transfer Limit (INR)</label>
                <input
                  type="number"
                  min="1000"
                  max="1000000"
                  step="100"
                  required
                  value={createForm.dailyTransferLimit}
                  onChange={(e) => setCreateForm({ ...createForm, dailyTransferLimit: e.target.value })}
                  className="w-full px-3.5 py-2.5 rounded-xl border border-slate-200 dark:border-slate-700 bg-transparent text-sm"
                />
              </div>
              <button
                type="submit"
                className="w-full py-2.5 rounded-xl bg-navy-900 dark:bg-emerald-500 text-white dark:text-navy-950 font-semibold text-sm"
              >
                Create Account
              </button>
            </form>
          </div>
        </div>
      )}

      {/* Deposit / Withdraw Modal */}
      {fundModal && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-950/60 p-4">
          <div className="w-full max-w-md bg-white dark:bg-slate-900 rounded-3xl p-6 border border-slate-200 dark:border-slate-800 space-y-4">
            <div className="flex items-center justify-between">
              <h3 className="text-lg font-bold text-navy-900 dark:text-white">
                {fundModal.mode === 'deposit' ? 'Simulated Demo Deposit' : 'Simulated Demo Withdrawal'}
              </h3>
              <button type="button" onClick={() => setFundModal(null)}>
                <X className="w-5 h-5 text-slate-400" />
              </button>
            </div>
            <p className="text-[11px] px-3 py-1.5 rounded-xl bg-amber-50 dark:bg-amber-950/30 text-amber-700 dark:text-amber-300">
              Simulated Banking Operation: Virtual funds only (max ₹1,00,000 per demo request).
            </p>
            <p className="text-xs text-slate-500">
              Account: <span className="font-mono font-semibold">{fundModal.account.accountNumber}</span>
            </p>
            <form onSubmit={handleFundSubmit} className="space-y-3">
              <div>
                <label className="block text-xs font-medium text-slate-500 mb-1">Amount (INR)</label>
                <input
                  type="number"
                  min="1"
                  max="1000000"
                  step="0.01"
                  required
                  value={fundForm.amount}
                  onChange={(e) => setFundForm({ ...fundForm, amount: e.target.value })}
                  className="w-full px-3.5 py-2.5 rounded-xl border border-slate-200 dark:border-slate-700 bg-transparent text-sm"
                />
              </div>
              <div>
                <label className="block text-xs font-medium text-slate-500 mb-1">Category</label>
                <select
                  value={fundForm.category}
                  onChange={(e) => setFundForm({ ...fundForm, category: e.target.value })}
                  className="w-full px-3.5 py-2.5 rounded-xl border border-slate-200 dark:border-slate-700 bg-white dark:bg-slate-950 text-sm"
                >
                  {fundModal.mode === 'deposit' ? (
                    <>
                      <option value="DEPOSIT">DEPOSIT</option>
                      <option value="SALARY">SALARY</option>
                      <option value="REFUND">REFUND</option>
                    </>
                  ) : (
                    <>
                      <option value="WITHDRAWAL">WITHDRAWAL</option>
                      <option value="UTILITIES">UTILITIES</option>
                      <option value="FOOD">FOOD</option>
                      <option value="SHOPPING">SHOPPING</option>
                    </>
                  )}
                </select>
              </div>
              <div>
                <label className="block text-xs font-medium text-slate-500 mb-1">Description</label>
                <input
                  maxLength={255}
                  value={fundForm.description}
                  onChange={(e) => setFundForm({ ...fundForm, description: e.target.value })}
                  className="w-full px-3.5 py-2.5 rounded-xl border border-slate-200 dark:border-slate-700 bg-transparent text-sm"
                />
              </div>
              <button
                type="submit"
                className="w-full py-2.5 rounded-xl bg-navy-900 dark:bg-emerald-500 text-white dark:text-navy-950 font-semibold text-sm"
              >
                {fundModal.mode === 'deposit' ? 'Credit Demo Funds' : 'Confirm Withdrawal'}
              </button>
            </form>
          </div>
        </div>
      )}

      {/* Limit Modal */}
      {limitModal && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-950/60 p-4">
          <div className="w-full max-w-sm bg-white dark:bg-slate-900 rounded-3xl p-6 border border-slate-200 dark:border-slate-800 space-y-4">
            <div className="flex items-center justify-between">
              <h3 className="text-lg font-bold text-navy-900 dark:text-white">Update Daily Limit</h3>
              <button type="button" onClick={() => setLimitModal(null)}>
                <X className="w-5 h-5 text-slate-400" />
              </button>
            </div>
            <form onSubmit={handleUpdateLimit} className="space-y-3">
              <input
                type="number"
                min="1000"
                max="1000000"
                step="100"
                required
                value={limitValue}
                onChange={(e) => setLimitValue(e.target.value)}
                className="w-full px-3.5 py-2.5 rounded-xl border border-slate-200 dark:border-slate-700 bg-transparent text-sm"
              />
              <button
                type="submit"
                className="w-full py-2.5 rounded-xl bg-navy-900 dark:bg-emerald-500 text-white dark:text-navy-950 font-semibold text-sm"
              >
                Save Limit
              </button>
            </form>
          </div>
        </div>
      )}

      {/* Account Ledger Drawer Modal */}
      {ledgerAccount && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-950/60 p-4">
          <div className="w-full max-w-2xl bg-white dark:bg-slate-900 rounded-3xl p-6 border border-slate-200 dark:border-slate-800 space-y-4 max-h-[85vh] flex flex-col">
            <div className="flex items-center justify-between">
              <div>
                <h3 className="text-lg font-bold text-navy-900 dark:text-white">Immutable Account Ledger</h3>
                <p className="text-xs text-slate-500 font-mono">{ledgerAccount.accountNumber}</p>
              </div>
              <button type="button" onClick={() => setLedgerAccount(null)}>
                <X className="w-5 h-5 text-slate-400" />
              </button>
            </div>
            <div className="overflow-y-auto flex-1">
              {ledgerEntries.length === 0 ? (
                <p className="text-sm text-slate-500 py-8 text-center">No ledger entries for this account yet.</p>
              ) : (
                <table className="w-full text-left text-xs sm:text-sm">
                  <thead className="text-slate-500 border-b border-slate-200 dark:border-slate-800">
                    <tr>
                      <th className="py-2">Date</th>
                      <th className="py-2">Type</th>
                      <th className="py-2">Amount</th>
                      <th className="py-2">Balance After</th>
                      <th className="py-2">Description</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-slate-100 dark:divide-slate-800">
                    {ledgerEntries.map((entry) => (
                      <tr key={entry.id}>
                        <td className="py-2 text-xs text-slate-500">{new Date(entry.createdAt).toLocaleString()}</td>
                        <td className="py-2">
                          <span
                            className={`px-2 py-0.5 rounded-full text-[11px] font-semibold ${
                              entry.entryType === 'CREDIT'
                                ? 'bg-emerald-500/10 text-emerald-600'
                                : 'bg-rose-500/10 text-rose-600'
                            }`}
                          >
                            {entry.entryType}
                          </span>
                        </td>
                        <td className="py-2 font-semibold">{formatINR(entry.amount)}</td>
                        <td className="py-2 font-mono">{formatINR(entry.balanceAfter)}</td>
                        <td className="py-2 text-xs text-slate-500">{entry.description}</td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              )}
            </div>
          </div>
        </div>
      )}
    </DashboardLayout>
  )
}
