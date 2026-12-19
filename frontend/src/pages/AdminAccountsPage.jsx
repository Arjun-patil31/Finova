import { useCallback, useEffect, useState } from 'react'
import toast from 'react-hot-toast'
import { Lock, Unlock } from 'lucide-react'
import DashboardLayout from '../components/DashboardLayout'
import api, { extractErrorMessage } from '../lib/api'

function formatINR(value) {
  return new Intl.NumberFormat('en-IN', {
    style: 'currency',
    currency: 'INR',
    minimumFractionDigits: 2,
  }).format(Number(value || 0))
}

export default function AdminAccountsPage() {
  const [accounts, setAccounts] = useState([])
  const [status, setStatus] = useState('')
  const [search, setSearch] = useState('')
  const [loading, setLoading] = useState(true)

  const loadAccounts = useCallback(async () => {
    setLoading(true)
    try {
      const params = new URLSearchParams({ page: '0', size: '30' })
      if (status) params.set('status', status)
      if (search.trim()) params.set('search', search.trim())
      const res = await api.get(`/admin/accounts?${params.toString()}`)
      setAccounts(res.data?.data?.content || [])
    } catch (err) {
      toast.error(extractErrorMessage(err))
    } finally {
      setLoading(false)
    }
  }, [status, search])

  useEffect(() => {
    loadAccounts()
  }, [loadAccounts])

  const handleFreeze = async (account) => {
    const reason = window.prompt(`Enter reason to freeze account ${account.accountNumber}:`, 'Suspicious activity review')
    if (reason === null) return
    try {
      await api.post(`/admin/accounts/${account.id}/freeze?reason=${encodeURIComponent(reason)}`)
      toast.success('Account frozen')
      loadAccounts()
    } catch (err) {
      toast.error(extractErrorMessage(err))
    }
  }

  const handleUnfreeze = async (account) => {
    try {
      await api.post(`/admin/accounts/${account.id}/unfreeze`)
      toast.success('Account unfrozen')
      loadAccounts()
    } catch (err) {
      toast.error(extractErrorMessage(err))
    }
  }

  const handleAdminClose = async (account) => {
    if (!window.confirm(`Close zero-balance account ${account.accountNumber}?`)) return
    try {
      await api.post(`/admin/accounts/${account.id}/close`)
      toast.success('Account closed')
      loadAccounts()
    } catch (err) {
      toast.error(extractErrorMessage(err))
    }
  }

  return (
    <DashboardLayout
      title="Bank Account Governance"
      subtitle="Monitor customer accounts and freeze or unfreeze accounts with full audit logging"
    >
      <div className="bg-white dark:bg-slate-900 rounded-2xl border border-slate-200 dark:border-slate-800 shadow-card overflow-hidden">
        <div className="p-5 border-b border-slate-200 dark:border-slate-800 flex flex-wrap items-center justify-between gap-3">
          <div>
            <h2 className="text-base font-bold text-navy-900 dark:text-white">Customer Bank Accounts</h2>
            <p className="text-xs text-slate-500">Unrestricted balance editing is disabled by design</p>
          </div>
          <div className="flex flex-wrap gap-2">
            <input
              value={search}
              onChange={(e) => setSearch(e.target.value)}
              placeholder="Search account # or owner..."
              className="px-3 py-2 rounded-xl border border-slate-200 dark:border-slate-700 bg-transparent text-xs"
            />
            <select
              value={status}
              onChange={(e) => setStatus(e.target.value)}
              className="px-3 py-2 rounded-xl border border-slate-200 dark:border-slate-700 bg-white dark:bg-slate-950 text-xs"
            >
              <option value="">All Statuses</option>
              <option value="ACTIVE">ACTIVE</option>
              <option value="FROZEN">FROZEN</option>
              <option value="INACTIVE">INACTIVE</option>
              <option value="CLOSED">CLOSED</option>
            </select>
          </div>
        </div>

        <div className="overflow-x-auto">
          <table className="w-full text-left text-xs sm:text-sm">
            <thead className="bg-slate-50 dark:bg-slate-800/50 text-slate-500 border-b border-slate-200 dark:border-slate-800">
              <tr>
                <th className="py-3 px-4 font-semibold">Account #</th>
                <th className="py-3 px-4 font-semibold">Customer</th>
                <th className="py-3 px-4 font-semibold">Type</th>
                <th className="py-3 px-4 font-semibold">Balance</th>
                <th className="py-3 px-4 font-semibold">Status</th>
                <th className="py-3 px-4 font-semibold text-right">Governance</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100 dark:divide-slate-800">
              {loading ? (
                <tr>
                  <td colSpan={6} className="py-10 text-center text-slate-400">
                    Loading bank accounts...
                  </td>
                </tr>
              ) : accounts.length === 0 ? (
                <tr>
                  <td colSpan={6} className="py-10 text-center text-slate-500">
                    No accounts found.
                  </td>
                </tr>
              ) : (
                accounts.map((acc) => (
                  <tr key={acc.id}>
                    <td className="py-3 px-4 font-mono text-xs text-navy-900 dark:text-white">
                      {acc.accountNumber}
                    </td>
                    <td className="py-3 px-4">
                      <span className="font-semibold text-navy-900 dark:text-white block">{acc.ownerName}</span>
                      <span className="text-[11px] text-slate-400">{acc.ownerEmail}</span>
                    </td>
                    <td className="py-3 px-4 text-xs">{acc.accountType}</td>
                    <td className="py-3 px-4 font-bold">{formatINR(acc.balance)}</td>
                    <td className="py-3 px-4">
                      <span
                        className={`px-2 py-0.5 rounded-full text-xs font-semibold ${
                          acc.status === 'ACTIVE'
                            ? 'bg-emerald-500/10 text-emerald-600'
                            : acc.status === 'FROZEN'
                            ? 'bg-rose-500/10 text-rose-600'
                            : 'bg-slate-200 dark:bg-slate-800 text-slate-600'
                        }`}
                      >
                        {acc.status}
                      </span>
                    </td>
                    <td className="py-3 px-4 text-right space-x-3">
                      {acc.status === 'ACTIVE' && (
                        <button
                          type="button"
                          onClick={() => handleFreeze(acc)}
                          className="inline-flex items-center gap-1 text-xs font-semibold text-rose-600 hover:underline"
                        >
                          <Lock className="w-3.5 h-3.5" /> Freeze
                        </button>
                      )}
                      {acc.status === 'FROZEN' && (
                        <button
                          type="button"
                          onClick={() => handleUnfreeze(acc)}
                          className="inline-flex items-center gap-1 text-xs font-semibold text-emerald-600 hover:underline"
                        >
                          <Unlock className="w-3.5 h-3.5" /> Unfreeze
                        </button>
                      )}
                      {acc.status !== 'CLOSED' && Number(acc.balance) === 0 && (
                        <button
                          type="button"
                          onClick={() => handleAdminClose(acc)}
                          className="text-xs font-semibold text-slate-600 hover:underline"
                        >
                          Close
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
    </DashboardLayout>
  )
}
