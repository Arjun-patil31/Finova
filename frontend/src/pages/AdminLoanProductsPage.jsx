import { useCallback, useEffect, useState } from 'react'
import toast from 'react-hot-toast'
import { Edit2, Plus, X } from 'lucide-react'
import DashboardLayout from '../components/DashboardLayout'
import api, { extractErrorMessage } from '../lib/api'

function formatINR(value) {
  return new Intl.NumberFormat('en-IN', {
    style: 'currency',
    currency: 'INR',
    maximumFractionDigits: 0,
  }).format(Number(value || 0))
}

const EMPTY_FORM = {
  code: '',
  name: '',
  category: 'PERSONAL',
  description: '',
  minAmount: '50000',
  maxAmount: '2500000',
  annualInterestRate: '11.50',
  minMonthlyIncome: '25000',
  minTenureMonths: '6',
  maxTenureMonths: '60',
  eligibilityRequirements: '',
  active: true,
}

export default function AdminLoanProductsPage() {
  const [products, setProducts] = useState([])
  const [loading, setLoading] = useState(true)
  const [modalOpen, setModalOpen] = useState(false)
  const [editingId, setEditingId] = useState(null)
  const [form, setForm] = useState(EMPTY_FORM)

  const loadProducts = useCallback(async () => {
    setLoading(true)
    try {
      const res = await api.get('/admin/loan-products')
      setProducts(res.data?.data || [])
    } catch (err) {
      toast.error(extractErrorMessage(err))
    } finally {
      setLoading(false)
    }
  }, [])

  useEffect(() => {
    loadProducts()
  }, [loadProducts])

  const openCreate = () => {
    setEditingId(null)
    setForm(EMPTY_FORM)
    setModalOpen(true)
  }

  const openEdit = (p) => {
    setEditingId(p.id)
    setForm({
      code: p.code,
      name: p.name,
      category: p.category,
      description: p.description,
      minAmount: String(p.minAmount),
      maxAmount: String(p.maxAmount),
      annualInterestRate: String(p.annualInterestRate),
      minMonthlyIncome: String(p.minMonthlyIncome),
      minTenureMonths: String(p.minTenureMonths),
      maxTenureMonths: String(p.maxTenureMonths),
      eligibilityRequirements: p.eligibilityRequirements,
      active: p.active,
    })
    setModalOpen(true)
  }

  const handleSave = async (e) => {
    e.preventDefault()
    const payload = {
      ...form,
      minAmount: Number(form.minAmount),
      maxAmount: Number(form.maxAmount),
      annualInterestRate: Number(form.annualInterestRate),
      minMonthlyIncome: Number(form.minMonthlyIncome),
      minTenureMonths: Number(form.minTenureMonths),
      maxTenureMonths: Number(form.maxTenureMonths),
    }
    try {
      if (editingId) {
        await api.put(`/admin/loan-products/${editingId}`, payload)
        toast.success('Loan product updated')
      } else {
        await api.post('/admin/loan-products', payload)
        toast.success('Loan product created')
      }
      setModalOpen(false)
      loadProducts()
    } catch (err) {
      toast.error(extractErrorMessage(err))
    }
  }

  const handleToggle = async (p) => {
    try {
      await api.patch(`/admin/loan-products/${p.id}/status?active=${!p.active}`)
      toast.success(`Product ${!p.active ? 'activated' : 'deactivated'}`)
      loadProducts()
    } catch (err) {
      toast.error(extractErrorMessage(err))
    }
  }

  return (
    <DashboardLayout
      title="Loan Products & Interest Rates"
      subtitle="Configure simulated loan categories, interest rates, income floors, and tenure limits"
    >
      <div className="space-y-5">
        <div className="flex justify-end">
          <button
            type="button"
            onClick={openCreate}
            className="inline-flex items-center gap-1.5 px-4 py-2.5 rounded-xl bg-navy-900 dark:bg-emerald-500 text-white dark:text-navy-950 text-xs font-semibold"
          >
            <Plus className="w-4 h-4" /> New Loan Product
          </button>
        </div>

        <div className="bg-white dark:bg-slate-900 rounded-2xl border border-slate-200 dark:border-slate-800 shadow-card overflow-hidden">
          <div className="overflow-x-auto">
            <table className="w-full text-left text-xs sm:text-sm">
              <thead className="bg-slate-50 dark:bg-slate-800/50 text-slate-500 border-b border-slate-200 dark:border-slate-800">
                <tr>
                  <th className="py-3 px-4 font-semibold">Product</th>
                  <th className="py-3 px-4 font-semibold">Category</th>
                  <th className="py-3 px-4 font-semibold">Rate</th>
                  <th className="py-3 px-4 font-semibold">Amount Range</th>
                  <th className="py-3 px-4 font-semibold">Tenure</th>
                  <th className="py-3 px-4 font-semibold">Status</th>
                  <th className="py-3 px-4 font-semibold text-right">Actions</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100 dark:divide-slate-800">
                {loading ? (
                  <tr>
                    <td colSpan={7} className="py-10 text-center text-slate-400">
                      Loading loan products...
                    </td>
                  </tr>
                ) : (
                  products.map((p) => (
                    <tr key={p.id}>
                      <td className="py-3 px-4">
                        <span className="font-bold block">{p.name}</span>
                        <span className="font-mono text-[11px] text-slate-400">{p.code}</span>
                      </td>
                      <td className="py-3 px-4 text-xs">{p.category}</td>
                      <td className="py-3 px-4 font-bold text-emerald-600">{p.annualInterestRate}% p.a.</td>
                      <td className="py-3 px-4 text-xs">
                        {formatINR(p.minAmount)} – {formatINR(p.maxAmount)}
                      </td>
                      <td className="py-3 px-4 text-xs">
                        {p.minTenureMonths}–{p.maxTenureMonths}m
                      </td>
                      <td className="py-3 px-4">
                        <span
                          className={`px-2 py-0.5 rounded-full text-[11px] font-semibold ${
                            p.active ? 'bg-emerald-500/10 text-emerald-600' : 'bg-slate-200 dark:bg-slate-800 text-slate-500'
                          }`}
                        >
                          {p.active ? 'Active' : 'Inactive'}
                        </span>
                      </td>
                      <td className="py-3 px-4 text-right space-x-3">
                        <button
                          type="button"
                          onClick={() => openEdit(p)}
                          className="inline-flex items-center gap-1 text-xs font-semibold text-navy-700 dark:text-emerald-400 hover:underline"
                        >
                          <Edit2 className="w-3.5 h-3.5" /> Edit
                        </button>
                        <button
                          type="button"
                          onClick={() => handleToggle(p)}
                          className="text-xs font-semibold text-slate-600 dark:text-slate-300 hover:underline"
                        >
                          {p.active ? 'Deactivate' : 'Activate'}
                        </button>
                      </td>
                    </tr>
                  ))
                )}
              </tbody>
            </table>
          </div>
        </div>
      </div>

      {modalOpen && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-950/60 p-4">
          <div className="w-full max-w-lg bg-white dark:bg-slate-900 rounded-3xl p-6 border border-slate-200 dark:border-slate-800 max-h-[90vh] overflow-y-auto space-y-4">
            <div className="flex items-center justify-between">
              <h3 className="text-lg font-bold text-navy-900 dark:text-white">
                {editingId ? 'Edit Loan Product' : 'Create Loan Product'}
              </h3>
              <button type="button" onClick={() => setModalOpen(false)}>
                <X className="w-5 h-5 text-slate-400" />
              </button>
            </div>
            <form onSubmit={handleSave} className="space-y-3 text-xs">
              <div className="grid grid-cols-2 gap-3">
                <input
                  required
                  placeholder="Code (e.g. FINV_GOLD)"
                  value={form.code}
                  onChange={(e) => setForm({ ...form, code: e.target.value })}
                  className="px-3 py-2 rounded-xl border border-slate-200 dark:border-slate-700 bg-transparent"
                />
                <select
                  value={form.category}
                  onChange={(e) => setForm({ ...form, category: e.target.value })}
                  className="px-3 py-2 rounded-xl border border-slate-200 dark:border-slate-700 bg-white dark:bg-slate-950"
                >
                  <option value="PERSONAL">PERSONAL</option>
                  <option value="HOME">HOME</option>
                  <option value="VEHICLE">VEHICLE</option>
                  <option value="EDUCATION">EDUCATION</option>
                  <option value="BUSINESS">BUSINESS</option>
                </select>
              </div>
              <input
                required
                placeholder="Loan Product Name"
                value={form.name}
                onChange={(e) => setForm({ ...form, name: e.target.value })}
                className="w-full px-3 py-2 rounded-xl border border-slate-200 dark:border-slate-700 bg-transparent"
              />
              <textarea
                required
                rows={2}
                placeholder="Description"
                value={form.description}
                onChange={(e) => setForm({ ...form, description: e.target.value })}
                className="w-full px-3 py-2 rounded-xl border border-slate-200 dark:border-slate-700 bg-transparent"
              />
              <div className="grid grid-cols-2 gap-3">
                <input
                  type="number"
                  required
                  placeholder="Min Amount"
                  value={form.minAmount}
                  onChange={(e) => setForm({ ...form, minAmount: e.target.value })}
                  className="px-3 py-2 rounded-xl border border-slate-200 dark:border-slate-700 bg-transparent"
                />
                <input
                  type="number"
                  required
                  placeholder="Max Amount"
                  value={form.maxAmount}
                  onChange={(e) => setForm({ ...form, maxAmount: e.target.value })}
                  className="px-3 py-2 rounded-xl border border-slate-200 dark:border-slate-700 bg-transparent"
                />
                <input
                  type="number"
                  step="0.01"
                  required
                  placeholder="Annual Rate (%)"
                  value={form.annualInterestRate}
                  onChange={(e) => setForm({ ...form, annualInterestRate: e.target.value })}
                  className="px-3 py-2 rounded-xl border border-slate-200 dark:border-slate-700 bg-transparent"
                />
                <input
                  type="number"
                  required
                  placeholder="Min Monthly Income"
                  value={form.minMonthlyIncome}
                  onChange={(e) => setForm({ ...form, minMonthlyIncome: e.target.value })}
                  className="px-3 py-2 rounded-xl border border-slate-200 dark:border-slate-700 bg-transparent"
                />
                <input
                  type="number"
                  required
                  placeholder="Min Tenure (Months)"
                  value={form.minTenureMonths}
                  onChange={(e) => setForm({ ...form, minTenureMonths: e.target.value })}
                  className="px-3 py-2 rounded-xl border border-slate-200 dark:border-slate-700 bg-transparent"
                />
                <input
                  type="number"
                  required
                  placeholder="Max Tenure (Months)"
                  value={form.maxTenureMonths}
                  onChange={(e) => setForm({ ...form, maxTenureMonths: e.target.value })}
                  className="px-3 py-2 rounded-xl border border-slate-200 dark:border-slate-700 bg-transparent"
                />
              </div>
              <textarea
                required
                rows={2}
                placeholder="Eligibility requirements"
                value={form.eligibilityRequirements}
                onChange={(e) => setForm({ ...form, eligibilityRequirements: e.target.value })}
                className="w-full px-3 py-2 rounded-xl border border-slate-200 dark:border-slate-700 bg-transparent"
              />
              <button
                type="submit"
                className="w-full py-2.5 rounded-xl bg-navy-900 dark:bg-emerald-500 text-white dark:text-navy-950 font-semibold text-sm"
              >
                Save Product
              </button>
            </form>
          </div>
        </div>
      )}
    </DashboardLayout>
  )
}
