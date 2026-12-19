import { useCallback, useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import toast from 'react-hot-toast'
import { Plus, Search, Send, Trash2, Users, X } from 'lucide-react'
import DashboardLayout from '../components/DashboardLayout'
import api, { extractErrorMessage } from '../lib/api'

export default function BeneficiariesPage() {
  const [beneficiaries, setBeneficiaries] = useState([])
  const [recent, setRecent] = useState([])
  const [loading, setLoading] = useState(true)
  const [search, setSearch] = useState('')
  const [modalOpen, setModalOpen] = useState(false)
  const [form, setForm] = useState({ beneficiaryName: '', accountNumber: '', ifscCode: '', nickname: '' })

  const loadData = useCallback(async () => {
    setLoading(true)
    try {
      const q = search.trim() ? `?search=${encodeURIComponent(search.trim())}` : ''
      const [bRes, rRes] = await Promise.all([api.get(`/beneficiaries${q}`), api.get('/beneficiaries/recent')])
      setBeneficiaries(bRes.data?.data || [])
      setRecent(rRes.data?.data || [])
    } catch (err) {
      toast.error(extractErrorMessage(err))
    } finally {
      setLoading(false)
    }
  }, [search])

  useEffect(() => {
    loadData()
  }, [loadData])

  const handleValidateAccount = async () => {
    if (!form.accountNumber.trim()) return
    try {
      const res = await api.get(`/accounts/lookup?accountNumber=${encodeURIComponent(form.accountNumber.trim())}`)
      const info = res.data?.data
      setForm((prev) => ({
        ...prev,
        beneficiaryName: prev.beneficiaryName || info.accountHolderName,
        ifscCode: info.ifscCode,
      }))
      toast.success(`Verified: ${info.accountHolderName}`)
    } catch (err) {
      toast.error(extractErrorMessage(err))
    }
  }

  const handleAdd = async (e) => {
    e.preventDefault()
    try {
      await api.post('/beneficiaries', form)
      toast.success('Beneficiary saved!')
      setModalOpen(false)
      setForm({ beneficiaryName: '', accountNumber: '', ifscCode: '', nickname: '' })
      loadData()
    } catch (err) {
      toast.error(extractErrorMessage(err))
    }
  }

  const handleDelete = async (id, name) => {
    if (!window.confirm(`Remove ${name} from saved beneficiaries?`)) return
    try {
      await api.delete(`/beneficiaries/${id}`)
      toast.success('Beneficiary removed')
      loadData()
    } catch (err) {
      toast.error(extractErrorMessage(err))
    }
  }

  return (
    <DashboardLayout
      title="Beneficiaries"
      subtitle="Validate, manage, and transfer quickly to saved recipients"
    >
      <div className="space-y-6">
        <div className="flex flex-wrap items-center justify-between gap-3">
          <h2 className="text-base font-bold text-navy-900 dark:text-white">
            Saved Beneficiaries ({beneficiaries.length})
          </h2>
          <div className="flex items-center gap-2.5">
            <input
              value={search}
              onChange={(e) => setSearch(e.target.value)}
              placeholder="Search beneficiaries..."
              className="px-3 py-2 rounded-xl border border-slate-200 dark:border-slate-700 bg-white dark:bg-slate-900 text-xs outline-none"
            />
            <button
              type="button"
              onClick={() => setModalOpen(true)}
              className="inline-flex items-center gap-2 px-4 py-2.5 rounded-xl bg-navy-900 dark:bg-emerald-500 text-white dark:text-navy-950 text-xs font-semibold"
            >
              <Plus className="w-4 h-4" /> Add Beneficiary
            </button>
          </div>
        </div>

        {/* Recent Recipients */}
        {recent.length > 0 && (
          <div className="bg-white dark:bg-slate-900 rounded-2xl p-5 border border-slate-200 dark:border-slate-800 shadow-card">
            <h3 className="text-xs font-bold uppercase tracking-wider text-slate-500 mb-3">Recent Recipients</h3>
            <div className="flex flex-wrap gap-3">
              {recent.map((r) => (
                <Link
                  key={r.accountNumber}
                  to={`/dashboard/transfer?accountNumber=${encodeURIComponent(r.accountNumber)}`}
                  className="px-4 py-2.5 rounded-2xl border border-slate-200 dark:border-slate-700 hover:border-emerald-400 text-xs flex items-center gap-2.5 transition"
                >
                  <div className="w-7 h-7 rounded-full bg-emerald-500/15 text-emerald-600 font-bold flex items-center justify-center">
                    {r.recipientName?.[0]}
                  </div>
                  <div>
                    <p className="font-semibold text-navy-900 dark:text-white">{r.recipientName}</p>
                    <p className="text-[11px] text-slate-400 font-mono">{r.accountNumber}</p>
                  </div>
                </Link>
              ))}
            </div>
          </div>
        )}

        {/* Saved List */}
        <div className="bg-white dark:bg-slate-900 rounded-2xl border border-slate-200 dark:border-slate-800 shadow-card overflow-hidden">
          {loading ? (
            <div className="p-8 text-center text-sm text-slate-400">Loading beneficiaries...</div>
          ) : beneficiaries.length === 0 ? (
            <div className="p-12 text-center space-y-2">
              <Users className="w-10 h-10 text-slate-300 mx-auto" />
              <p className="text-sm text-slate-500">No saved beneficiaries yet.</p>
            </div>
          ) : (
            <div className="divide-y divide-slate-100 dark:divide-slate-800">
              {beneficiaries.map((b) => (
                <div key={b.id} className="p-4 sm:p-5 flex flex-wrap items-center justify-between gap-4">
                  <div>
                    <div className="flex items-center gap-2">
                      <span className="font-bold text-sm text-navy-900 dark:text-white">{b.beneficiaryName}</span>
                      {b.nickname && (
                        <span className="px-2 py-0.5 rounded-full bg-slate-100 dark:bg-slate-800 text-[11px]">
                          {b.nickname}
                        </span>
                      )}
                      <span
                        className={`px-2 py-0.5 rounded-full text-[10px] font-semibold ${
                          b.targetAccountStatus === 'ACTIVE'
                            ? 'bg-emerald-500/10 text-emerald-600'
                            : 'bg-rose-500/10 text-rose-600'
                        }`}
                      >
                        {b.targetAccountStatus}
                      </span>
                    </div>
                    <p className="text-xs text-slate-500 font-mono mt-1">
                      Account: {b.accountNumber} · IFSC: {b.ifscCode}
                    </p>
                  </div>
                  <div className="flex items-center gap-2">
                    <Link
                      to={`/dashboard/transfer?beneficiaryId=${b.id}`}
                      className="inline-flex items-center gap-1.5 px-3.5 py-2 rounded-xl bg-navy-900 dark:bg-emerald-500 text-white dark:text-navy-950 text-xs font-semibold"
                    >
                      <Send className="w-3.5 h-3.5" /> Transfer
                    </Link>
                    <button
                      type="button"
                      onClick={() => handleDelete(b.id, b.beneficiaryName)}
                      className="p-2 rounded-xl text-rose-600 hover:bg-rose-50 dark:hover:bg-rose-950/30"
                    >
                      <Trash2 className="w-4 h-4" />
                    </button>
                  </div>
                </div>
              ))}
            </div>
          )}
        </div>
      </div>

      {/* Add Beneficiary Modal */}
      {modalOpen && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-950/60 p-4">
          <div className="w-full max-w-md bg-white dark:bg-slate-900 rounded-3xl p-6 border border-slate-200 dark:border-slate-800 space-y-4">
            <div className="flex items-center justify-between">
              <h3 className="text-lg font-bold text-navy-900 dark:text-white">Add Beneficiary</h3>
              <button type="button" onClick={() => setModalOpen(false)}>
                <X className="w-5 h-5 text-slate-400" />
              </button>
            </div>
            <form onSubmit={handleAdd} className="space-y-3">
              <div>
                <label className="block text-xs font-medium text-slate-500 mb-1">Account Number</label>
                <div className="flex gap-2">
                  <input
                    required
                    value={form.accountNumber}
                    onChange={(e) => setForm({ ...form, accountNumber: e.target.value })}
                    placeholder="4010..."
                    className="flex-1 px-3 py-2 rounded-xl border border-slate-200 dark:border-slate-700 bg-transparent text-sm font-mono"
                  />
                  <button
                    type="button"
                    onClick={handleValidateAccount}
                    className="px-3 py-2 rounded-xl border border-slate-200 dark:border-slate-700 text-xs font-semibold inline-flex items-center gap-1"
                  >
                    <Search className="w-3.5 h-3.5" /> Lookup
                  </button>
                </div>
              </div>
              <input
                required
                placeholder="IFSC Code (e.g. FINV0000101)"
                value={form.ifscCode}
                onChange={(e) => setForm({ ...form, ifscCode: e.target.value })}
                className="w-full px-3 py-2 rounded-xl border border-slate-200 dark:border-slate-700 bg-transparent text-sm font-mono"
              />
              <input
                required
                placeholder="Beneficiary Full Name"
                value={form.beneficiaryName}
                onChange={(e) => setForm({ ...form, beneficiaryName: e.target.value })}
                className="w-full px-3 py-2 rounded-xl border border-slate-200 dark:border-slate-700 bg-transparent text-sm"
              />
              <input
                placeholder="Nickname (optional)"
                value={form.nickname}
                onChange={(e) => setForm({ ...form, nickname: e.target.value })}
                className="w-full px-3 py-2 rounded-xl border border-slate-200 dark:border-slate-700 bg-transparent text-sm"
              />
              <button
                type="submit"
                className="w-full py-2.5 rounded-xl bg-navy-900 dark:bg-emerald-500 text-white dark:text-navy-950 font-semibold text-sm"
              >
                Save Beneficiary
              </button>
            </form>
          </div>
        </div>
      )}
    </DashboardLayout>
  )
}
