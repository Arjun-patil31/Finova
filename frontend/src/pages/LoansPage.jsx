import { useCallback, useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import toast from 'react-hot-toast'
import { CheckCircle2, Eye, FileUp, Landmark, ShieldCheck, Sparkles, X } from 'lucide-react'
import DashboardLayout from '../components/DashboardLayout'
import api, { extractErrorMessage } from '../lib/api'

function formatINR(value) {
  return new Intl.NumberFormat('en-IN', {
    style: 'currency',
    currency: 'INR',
    maximumFractionDigits: 0,
  }).format(Number(value || 0))
}

export default function LoansPage() {
  const [tab, setTab] = useState('products') // 'products' | 'apply' | 'applications'
  const [products, setProducts] = useState([])
  const [accounts, setAccounts] = useState([])
  const [applications, setApplications] = useState([])
  const [loading, setLoading] = useState(true)

  const [form, setForm] = useState({
    loanTypeId: '',
    disbursementAccountId: '',
    requestedAmount: '300000',
    tenureMonths: '36',
    purpose: 'Home improvement & personal needs',
    employmentType: 'SALARIED',
    employerName: 'Finova Tech Pvt Ltd',
    employmentYears: '3',
    monthlyIncome: '85000',
    existingMonthlyObligations: '5000',
    simulatedCreditScore: '760',
  })

  const [eligibilityResult, setEligibilityResult] = useState(null)
  const [checkingEligibility, setCheckingEligibility] = useState(false)
  const [submitting, setSubmitting] = useState(false)

  const [detailApp, setDetailApp] = useState(null)
  const [supportDocType, setSupportDocType] = useState('INCOME_PROOF')
  const [supportFile, setSupportFile] = useState(null)
  const [uploadingDoc, setUploadingDoc] = useState(false)

  const loadAll = useCallback(async () => {
    setLoading(true)
    try {
      const [prodRes, accRes, appRes] = await Promise.all([
        api.get('/loans/products'),
        api.get('/accounts/me'),
        api.get('/loans/applications/me'),
      ])
      const prods = prodRes.data?.data || []
      const activeAccs = (accRes.data?.data || []).filter((a) => a.status === 'ACTIVE')
      setProducts(prods)
      setAccounts(activeAccs)
      setApplications(appRes.data?.data || [])

      setForm((prev) => ({
        ...prev,
        loanTypeId: prev.loanTypeId || (prods[0]?.id ?? ''),
        disbursementAccountId: prev.disbursementAccountId || (activeAccs[0]?.id ?? ''),
      }))
    } catch (err) {
      toast.error(extractErrorMessage(err))
    } finally {
      setLoading(false)
    }
  }, [])

  useEffect(() => {
    loadAll()
  }, [loadAll])

  const handleCheckEligibility = async (e) => {
    e.preventDefault()
    setCheckingEligibility(true)
    try {
      const res = await api.post('/loans/eligibility-check', {
        loanTypeId: form.loanTypeId,
        requestedAmount: Number(form.requestedAmount),
        tenureMonths: Number(form.tenureMonths),
        monthlyIncome: Number(form.monthlyIncome),
        existingMonthlyObligations: Number(form.existingMonthlyObligations),
        simulatedCreditScore: Number(form.simulatedCreditScore),
        employmentType: form.employmentType,
        employmentYears: Number(form.employmentYears),
      })
      setEligibilityResult(res.data?.data)
      toast.success('Indicative risk score calculated')
    } catch (err) {
      toast.error(extractErrorMessage(err))
    } finally {
      setCheckingEligibility(false)
    }
  }

  const handleSubmitApplication = async (e) => {
    e.preventDefault()
    setSubmitting(true)
    try {
      await api.post('/loans/applications', {
        loanTypeId: form.loanTypeId,
        disbursementAccountId: form.disbursementAccountId || null,
        requestedAmount: Number(form.requestedAmount),
        tenureMonths: Number(form.tenureMonths),
        purpose: form.purpose,
        employmentType: form.employmentType,
        employerName: form.employerName,
        employmentYears: Number(form.employmentYears),
        monthlyIncome: Number(form.monthlyIncome),
        existingMonthlyObligations: Number(form.existingMonthlyObligations),
        simulatedCreditScore: Number(form.simulatedCreditScore),
      })
      toast.success('Loan application submitted!')
      setTab('applications')
      loadAll()
    } catch (err) {
      toast.error(extractErrorMessage(err))
    } finally {
      setSubmitting(false)
    }
  }

  const openDetail = async (appId) => {
    try {
      const res = await api.get(`/loans/applications/${appId}`)
      setDetailApp(res.data?.data)
    } catch (err) {
      toast.error(extractErrorMessage(err))
    }
  }

  const handleUploadSupporting = async (e) => {
    e.preventDefault()
    if (!supportFile || !detailApp) return
    setUploadingDoc(true)
    try {
      const fd = new FormData()
      fd.append('documentType', supportDocType)
      fd.append('file', supportFile)
      await api.post(`/loans/applications/${detailApp.id}/documents`, fd, {
        headers: { 'Content-Type': 'multipart/form-data' },
      })
      toast.success('Supporting document uploaded')
      setSupportFile(null)
      openDetail(detailApp.id)
      loadAll()
    } catch (err) {
      toast.error(extractErrorMessage(err))
    } finally {
      setUploadingDoc(false)
    }
  }

  const handleCancelApp = async (appId) => {
    if (!window.confirm('Cancel this loan application?')) return
    try {
      await api.post(`/loans/applications/${appId}/cancel`)
      toast.success('Application cancelled')
      setDetailApp(null)
      loadAll()
    } catch (err) {
      toast.error(extractErrorMessage(err))
    }
  }

  const handlePreviewLoanDoc = async (docId) => {
    try {
      const res = await api.get(`/loans/documents/${docId}/file`, { responseType: 'blob' })
      window.open(URL.createObjectURL(res.data), '_blank', 'noopener,noreferrer')
    } catch (err) {
      toast.error(extractErrorMessage(err))
    }
  }

  return (
    <DashboardLayout
      title="Loans & Applications"
      subtitle="Browse loan products, check indicative credit eligibility, and track your applications"
    >
      <div className="space-y-6">
        {/* Tabs */}
        <div className="inline-flex p-1.5 rounded-2xl bg-slate-200/70 dark:bg-slate-800 gap-1">
          {[
            { id: 'products', label: 'Loan Products & Eligibility' },
            { id: 'apply', label: 'Apply for Loan' },
            { id: 'applications', label: `My Applications (${applications.length})` },
          ].map((t) => (
            <button
              key={t.id}
              type="button"
              onClick={() => setTab(t.id)}
              className={`px-4 py-2 rounded-xl text-xs sm:text-sm font-semibold transition ${
                tab === t.id
                  ? 'bg-white dark:bg-slate-900 text-navy-900 dark:text-white shadow-sm'
                  : 'text-slate-600 dark:text-slate-400'
              }`}
            >
              {t.label}
            </button>
          ))}
        </div>

        {/* Tab 1: Products + Indicative Eligibility */}
        {tab === 'products' && (
          <div className="space-y-6">
            {loading ? (
              <div className="grid md:grid-cols-3 gap-4">
                <div className="h-44 rounded-3xl bg-slate-200/70 dark:bg-slate-800 animate-pulse" />
                <div className="h-44 rounded-3xl bg-slate-200/70 dark:bg-slate-800 animate-pulse" />
                <div className="h-44 rounded-3xl bg-slate-200/70 dark:bg-slate-800 animate-pulse" />
              </div>
            ) : (
              <div className="grid md:grid-cols-2 lg:grid-cols-3 gap-4">
                {products.map((p) => (
                  <div
                    key={p.id}
                    className="bg-white dark:bg-slate-900 rounded-3xl p-6 border border-slate-200 dark:border-slate-800 shadow-card flex flex-col justify-between space-y-4"
                  >
                    <div>
                      <div className="flex items-center justify-between">
                        <span className="px-2.5 py-1 rounded-full bg-emerald-500/10 text-emerald-600 text-xs font-bold">
                          {p.annualInterestRate}% p.a.
                        </span>
                        <span className="text-[11px] font-semibold text-slate-400">{p.category}</span>
                      </div>
                      <h3 className="mt-3 text-lg font-bold text-navy-900 dark:text-white">{p.name}</h3>
                      <p className="mt-1 text-xs text-slate-600 dark:text-slate-400 leading-relaxed">{p.description}</p>
                    </div>
                    <div className="space-y-2 pt-3 border-t border-slate-100 dark:border-slate-800 text-xs">
                      <div className="flex justify-between">
                        <span className="text-slate-500">Amount Range</span>
                        <span className="font-semibold">
                          {formatINR(p.minAmount)} – {formatINR(p.maxAmount)}
                        </span>
                      </div>
                      <div className="flex justify-between">
                        <span className="text-slate-500">Tenure</span>
                        <span className="font-semibold">
                          {p.minTenureMonths} – {p.maxTenureMonths} months
                        </span>
                      </div>
                      <div className="flex justify-between">
                        <span className="text-slate-500">Min Monthly Income</span>
                        <span className="font-semibold">{formatINR(p.minMonthlyIncome)}</span>
                      </div>
                      <button
                        type="button"
                        onClick={() => {
                          setForm((prev) => ({
                            ...prev,
                            loanTypeId: p.id,
                            requestedAmount: String(Math.max(Number(p.minAmount), 300000)),
                            tenureMonths: String(Math.max(p.minTenureMonths, Math.min(36, p.maxTenureMonths))),
                          }))
                          setTab('apply')
                        }}
                        className="mt-2 w-full py-2.5 rounded-xl bg-navy-900 dark:bg-emerald-500 text-white dark:text-navy-950 font-semibold text-xs"
                      >
                        Apply for {p.name}
                      </button>
                    </div>
                  </div>
                ))}
              </div>
            )}

            {/* Indicative Eligibility Checker */}
            <div className="grid lg:grid-cols-12 gap-6">
              <form
                onSubmit={handleCheckEligibility}
                className="lg:col-span-6 bg-white dark:bg-slate-900 rounded-3xl p-6 border border-slate-200 dark:border-slate-800 shadow-card space-y-4"
              >
                <h3 className="text-base font-bold text-navy-900 dark:text-white flex items-center gap-2">
                  <Sparkles className="w-4 h-4 text-emerald-500" /> Indicative Eligibility &amp; Credit Risk Check
                </h3>
                <div className="grid sm:grid-cols-2 gap-3">
                  <div>
                    <label className="text-xs text-slate-500">Loan Product</label>
                    <select
                      value={form.loanTypeId}
                      onChange={(e) => setForm({ ...form, loanTypeId: e.target.value })}
                      className="mt-1 w-full px-3 py-2 rounded-xl border border-slate-200 dark:border-slate-700 bg-white dark:bg-slate-950 text-xs"
                    >
                      {products.map((p) => (
                        <option key={p.id} value={p.id}>
                          {p.name} ({p.annualInterestRate}%)
                        </option>
                      ))}
                    </select>
                  </div>
                  <div>
                    <label className="text-xs text-slate-500">Requested Amount (INR)</label>
                    <input
                      type="number"
                      required
                      value={form.requestedAmount}
                      onChange={(e) => setForm({ ...form, requestedAmount: e.target.value })}
                      className="mt-1 w-full px-3 py-2 rounded-xl border border-slate-200 dark:border-slate-700 bg-transparent text-xs"
                    />
                  </div>
                  <div>
                    <label className="text-xs text-slate-500">Tenure (Months)</label>
                    <input
                      type="number"
                      required
                      value={form.tenureMonths}
                      onChange={(e) => setForm({ ...form, tenureMonths: e.target.value })}
                      className="mt-1 w-full px-3 py-2 rounded-xl border border-slate-200 dark:border-slate-700 bg-transparent text-xs"
                    />
                  </div>
                  <div>
                    <label className="text-xs text-slate-500">Monthly Income (INR)</label>
                    <input
                      type="number"
                      required
                      value={form.monthlyIncome}
                      onChange={(e) => setForm({ ...form, monthlyIncome: e.target.value })}
                      className="mt-1 w-full px-3 py-2 rounded-xl border border-slate-200 dark:border-slate-700 bg-transparent text-xs"
                    />
                  </div>
                  <div>
                    <label className="text-xs text-slate-500">Existing Monthly Obligations</label>
                    <input
                      type="number"
                      required
                      value={form.existingMonthlyObligations}
                      onChange={(e) => setForm({ ...form, existingMonthlyObligations: e.target.value })}
                      className="mt-1 w-full px-3 py-2 rounded-xl border border-slate-200 dark:border-slate-700 bg-transparent text-xs"
                    />
                  </div>
                  <div>
                    <label className="text-xs text-slate-500">Simulated Credit Score (300–900)</label>
                    <input
                      type="number"
                      min="300"
                      max="900"
                      required
                      value={form.simulatedCreditScore}
                      onChange={(e) => setForm({ ...form, simulatedCreditScore: e.target.value })}
                      className="mt-1 w-full px-3 py-2 rounded-xl border border-slate-200 dark:border-slate-700 bg-transparent text-xs"
                    />
                  </div>
                </div>
                <button
                  type="submit"
                  disabled={checkingEligibility}
                  className="w-full py-2.5 rounded-xl bg-navy-900 dark:bg-emerald-500 text-white dark:text-navy-950 font-semibold text-xs"
                >
                  {checkingEligibility ? 'Evaluating...' : 'Check Indicative Eligibility'}
                </button>
              </form>

              <div className="lg:col-span-6 bg-white dark:bg-slate-900 rounded-3xl p-6 border border-slate-200 dark:border-slate-800 shadow-card">
                {eligibilityResult ? (
                  <div className="space-y-4">
                    <div className="flex items-center justify-between">
                      <div>
                        <span className="text-xs text-slate-500">Demonstration Risk Score</span>
                        <p className="text-3xl font-extrabold text-navy-900 dark:text-white">
                          {eligibilityResult.totalScore} / 100
                        </p>
                      </div>
                      <span
                        className={`px-3 py-1 rounded-full text-xs font-bold ${
                          eligibilityResult.riskCategory === 'LOW_RISK'
                            ? 'bg-emerald-500/15 text-emerald-600'
                            : eligibilityResult.riskCategory === 'MEDIUM_RISK'
                            ? 'bg-amber-500/15 text-amber-600'
                            : 'bg-rose-500/15 text-rose-600'
                        }`}
                      >
                        {eligibilityResult.riskCategory}
                      </span>
                    </div>
                    <p className="text-xs font-medium text-slate-700 dark:text-slate-300">
                      {eligibilityResult.eligibilityRecommendation}
                    </p>
                    <div className="grid grid-cols-3 gap-2 text-xs bg-slate-50 dark:bg-slate-800/50 rounded-2xl p-3">
                      <div>
                        <span className="text-slate-400 block">Est. EMI</span>
                        <strong>{formatINR(eligibilityResult.estimatedMonthlyEmi)}</strong>
                      </div>
                      <div>
                        <span className="text-slate-400 block">DTI Ratio</span>
                        <strong>{(Number(eligibilityResult.debtToIncomeRatio) * 100).toFixed(1)}%</strong>
                      </div>
                      <div>
                        <span className="text-slate-400 block">Disposable</span>
                        <strong>{formatINR(eligibilityResult.remainingDisposableIncome)}</strong>
                      </div>
                    </div>
                    <ul className="text-[11px] text-slate-500 space-y-1 list-disc pl-4">
                      {eligibilityResult.contributingFactors?.map((f) => (
                        <li key={f}>{f}</li>
                      ))}
                    </ul>
                    <p className="text-[10px] text-slate-400 italic">{eligibilityResult.modelDisclaimer}</p>
                  </div>
                ) : (
                  <div className="h-full flex flex-col items-center justify-center text-center py-10 text-slate-400 text-sm">
                    <ShieldCheck className="w-9 h-9 mb-2 text-emerald-500/60" />
                    Run the indicative check to preview your 100-point credit risk breakdown.
                  </div>
                )}
              </div>
            </div>
          </div>
        )}

        {/* Tab 2: Submit Loan Application */}
        {tab === 'apply' && (
          <form
            onSubmit={handleSubmitApplication}
            className="bg-white dark:bg-slate-900 rounded-3xl p-6 border border-slate-200 dark:border-slate-800 shadow-card max-w-3xl space-y-5"
          >
            <h2 className="text-lg font-bold text-navy-900 dark:text-white flex items-center gap-2">
              <Landmark className="w-5 h-5 text-emerald-500" /> Submit Loan Application
            </h2>
            <div className="grid sm:grid-cols-2 gap-4">
              <div>
                <label className="block text-xs font-medium text-slate-500 mb-1">Loan Product</label>
                <select
                  required
                  value={form.loanTypeId}
                  onChange={(e) => setForm({ ...form, loanTypeId: e.target.value })}
                  className="w-full px-3.5 py-2.5 rounded-xl border border-slate-200 dark:border-slate-700 bg-white dark:bg-slate-950 text-sm"
                >
                  {products.map((p) => (
                    <option key={p.id} value={p.id}>
                      {p.name} ({p.annualInterestRate}% p.a.)
                    </option>
                  ))}
                </select>
              </div>
              <div>
                <label className="block text-xs font-medium text-slate-500 mb-1">Disbursement Account (Optional)</label>
                <select
                  value={form.disbursementAccountId}
                  onChange={(e) => setForm({ ...form, disbursementAccountId: e.target.value })}
                  className="w-full px-3.5 py-2.5 rounded-xl border border-slate-200 dark:border-slate-700 bg-white dark:bg-slate-950 text-sm"
                >
                  <option value="">Select later / no active account</option>
                  {accounts.map((a) => (
                    <option key={a.id} value={a.id}>
                      {a.accountType} · {a.accountNumber}
                    </option>
                  ))}
                </select>
              </div>
              <div>
                <label className="block text-xs font-medium text-slate-500 mb-1">Requested Amount (INR)</label>
                <input
                  type="number"
                  required
                  min="1000"
                  value={form.requestedAmount}
                  onChange={(e) => setForm({ ...form, requestedAmount: e.target.value })}
                  className="w-full px-3.5 py-2.5 rounded-xl border border-slate-200 dark:border-slate-700 bg-transparent text-sm"
                />
              </div>
              <div>
                <label className="block text-xs font-medium text-slate-500 mb-1">Tenure (Months)</label>
                <input
                  type="number"
                  required
                  min="3"
                  max="360"
                  value={form.tenureMonths}
                  onChange={(e) => setForm({ ...form, tenureMonths: e.target.value })}
                  className="w-full px-3.5 py-2.5 rounded-xl border border-slate-200 dark:border-slate-700 bg-transparent text-sm"
                />
              </div>
              <div>
                <label className="block text-xs font-medium text-slate-500 mb-1">Employment Type</label>
                <select
                  value={form.employmentType}
                  onChange={(e) => setForm({ ...form, employmentType: e.target.value })}
                  className="w-full px-3.5 py-2.5 rounded-xl border border-slate-200 dark:border-slate-700 bg-white dark:bg-slate-950 text-sm"
                >
                  <option value="SALARIED">SALARIED</option>
                  <option value="GOVERNMENT">GOVERNMENT</option>
                  <option value="SELF_EMPLOYED">SELF_EMPLOYED</option>
                  <option value="BUSINESS">BUSINESS</option>
                </select>
              </div>
              <div>
                <label className="block text-xs font-medium text-slate-500 mb-1">Employer / Business Name</label>
                <input
                  value={form.employerName}
                  onChange={(e) => setForm({ ...form, employerName: e.target.value })}
                  className="w-full px-3.5 py-2.5 rounded-xl border border-slate-200 dark:border-slate-700 bg-transparent text-sm"
                />
              </div>
              <div>
                <label className="block text-xs font-medium text-slate-500 mb-1">Years in Current Employment</label>
                <input
                  type="number"
                  min="0"
                  max="60"
                  required
                  value={form.employmentYears}
                  onChange={(e) => setForm({ ...form, employmentYears: e.target.value })}
                  className="w-full px-3.5 py-2.5 rounded-xl border border-slate-200 dark:border-slate-700 bg-transparent text-sm"
                />
              </div>
              <div>
                <label className="block text-xs font-medium text-slate-500 mb-1">Monthly Income (INR)</label>
                <input
                  type="number"
                  min="1000"
                  required
                  value={form.monthlyIncome}
                  onChange={(e) => setForm({ ...form, monthlyIncome: e.target.value })}
                  className="w-full px-3.5 py-2.5 rounded-xl border border-slate-200 dark:border-slate-700 bg-transparent text-sm"
                />
              </div>
              <div>
                <label className="block text-xs font-medium text-slate-500 mb-1">Existing Monthly Obligations</label>
                <input
                  type="number"
                  min="0"
                  required
                  value={form.existingMonthlyObligations}
                  onChange={(e) => setForm({ ...form, existingMonthlyObligations: e.target.value })}
                  className="w-full px-3.5 py-2.5 rounded-xl border border-slate-200 dark:border-slate-700 bg-transparent text-sm"
                />
              </div>
              <div>
                <label className="block text-xs font-medium text-slate-500 mb-1">Simulated Credit Score (300–900)</label>
                <input
                  type="number"
                  min="300"
                  max="900"
                  required
                  value={form.simulatedCreditScore}
                  onChange={(e) => setForm({ ...form, simulatedCreditScore: e.target.value })}
                  className="w-full px-3.5 py-2.5 rounded-xl border border-slate-200 dark:border-slate-700 bg-transparent text-sm"
                />
              </div>
            </div>
            <div>
              <label className="block text-xs font-medium text-slate-500 mb-1">Purpose of Loan</label>
              <input
                required
                minLength={4}
                maxLength={255}
                value={form.purpose}
                onChange={(e) => setForm({ ...form, purpose: e.target.value })}
                className="w-full px-3.5 py-2.5 rounded-xl border border-slate-200 dark:border-slate-700 bg-transparent text-sm"
              />
            </div>
            <button
              type="submit"
              disabled={submitting}
              className="px-6 py-3 rounded-xl bg-navy-900 dark:bg-emerald-500 text-white dark:text-navy-950 font-semibold text-sm"
            >
              {submitting ? 'Submitting Application...' : 'Submit Loan Application'}
            </button>
          </form>
        )}

        {/* Tab 3: My Applications */}
        {tab === 'applications' && (
          <div className="bg-white dark:bg-slate-900 rounded-2xl border border-slate-200 dark:border-slate-800 shadow-card overflow-hidden">
            {applications.length === 0 ? (
              <div className="p-12 text-center text-sm text-slate-500">No loan applications submitted yet.</div>
            ) : (
              <div className="divide-y divide-slate-100 dark:divide-slate-800">
                {applications.map((app) => (
                  <div key={app.id} className="p-5 flex flex-wrap items-center justify-between gap-4">
                    <div>
                      <div className="flex flex-wrap items-center gap-2">
                        <span className="font-mono text-xs font-bold text-navy-900 dark:text-white">
                          {app.applicationNumber}
                        </span>
                        <span className="font-bold text-sm">{app.agreedLoanName}</span>
                        <span className="px-2 py-0.5 rounded-full bg-slate-100 dark:bg-slate-800 text-[11px] font-semibold">
                          {app.status}
                        </span>
                        {app.riskAssessment && (
                          <span className="px-2 py-0.5 rounded-full bg-emerald-500/10 text-emerald-600 text-[11px] font-semibold">
                            Risk: {app.riskAssessment.totalScore}/100 ({app.riskAssessment.riskCategory})
                          </span>
                        )}
                      </div>
                      <p className="text-xs text-slate-500 mt-1">
                        Requested: <strong>{formatINR(app.requestedAmount)}</strong> · {app.tenureMonths} months @{' '}
                        {app.agreedInterestRate}% p.a.
                      </p>
                      {app.decisionReason && (
                        <p className="text-xs text-slate-600 dark:text-slate-300 mt-1">Note: {app.decisionReason}</p>
                      )}
                    </div>
                    <div className="flex items-center gap-2">
                      {(app.status === 'ACTIVE' || app.status === 'CLOSED') && (
                        <Link
                          to="/dashboard/repayments"
                          className="px-3.5 py-2 rounded-xl bg-emerald-500/15 text-emerald-600 text-xs font-semibold"
                        >
                          EMI Schedule →
                        </Link>
                      )}
                      <button
                        type="button"
                        onClick={() => openDetail(app.id)}
                        className="px-3.5 py-2 rounded-xl border border-slate-200 dark:border-slate-700 text-xs font-semibold inline-flex items-center gap-1.5"
                      >
                        <Eye className="w-3.5 h-3.5" /> Details &amp; Docs
                      </button>
                    </div>
                  </div>
                ))}
              </div>
            )}
          </div>
        )}
      </div>

      {/* Application Detail & Supporting Document Modal */}
      {detailApp && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-950/60 p-4">
          <div className="w-full max-w-2xl bg-white dark:bg-slate-900 rounded-3xl p-6 border border-slate-200 dark:border-slate-800 max-h-[90vh] overflow-y-auto space-y-5">
            <div className="flex items-center justify-between">
              <div>
                <h3 className="text-lg font-bold text-navy-900 dark:text-white">
                  {detailApp.agreedLoanName} ({detailApp.applicationNumber})
                </h3>
                <p className="text-xs text-slate-500">
                  Status: <strong>{detailApp.status}</strong> · {formatINR(detailApp.requestedAmount)} for{' '}
                  {detailApp.tenureMonths} months @ {detailApp.agreedInterestRate}%
                </p>
              </div>
              <button type="button" onClick={() => setDetailApp(null)}>
                <X className="w-5 h-5 text-slate-400" />
              </button>
            </div>

            {detailApp.riskAssessment && (
              <div className="rounded-2xl bg-slate-50 dark:bg-slate-800/50 p-4 space-y-2 text-xs">
                <div className="flex justify-between font-bold text-navy-900 dark:text-white">
                  <span>Credit Risk Score: {detailApp.riskAssessment.totalScore}/100</span>
                  <span>{detailApp.riskAssessment.riskCategory}</span>
                </div>
                <p className="text-slate-600 dark:text-slate-300">
                  {detailApp.riskAssessment.eligibilityRecommendation}
                </p>
              </div>
            )}

            {/* Supporting Docs */}
            <div className="space-y-3">
              <h4 className="text-sm font-bold text-navy-900 dark:text-white">Supporting Documents</h4>
              {detailApp.documents?.length > 0 && (
                <div className="space-y-2">
                  {detailApp.documents.map((d) => (
                    <div key={d.id} className="flex items-center justify-between p-3 rounded-xl border border-slate-200 dark:border-slate-800 text-xs">
                      <span>
                        <strong>{d.documentType}</strong> · {d.originalFilename}
                        {d.verified && <CheckCircle2 className="w-3.5 h-3.5 text-emerald-500 inline ml-1.5" />}
                      </span>
                      <button
                        type="button"
                        onClick={() => handlePreviewLoanDoc(d.id)}
                        className="text-emerald-600 font-semibold hover:underline"
                      >
                        Preview
                      </button>
                    </div>
                  ))}
                </div>
              )}

              {(detailApp.status === 'PENDING' || detailApp.status === 'DOCUMENTS_REQUIRED' || detailApp.status === 'VERIFIED') && (
                <form onSubmit={handleUploadSupporting} className="flex flex-wrap gap-2 items-center pt-1">
                  <select
                    value={supportDocType}
                    onChange={(e) => setSupportDocType(e.target.value)}
                    className="px-3 py-2 rounded-xl border border-slate-200 dark:border-slate-700 bg-white dark:bg-slate-950 text-xs"
                  >
                    <option value="INCOME_PROOF">INCOME_PROOF</option>
                    <option value="BANK_STATEMENT">BANK_STATEMENT</option>
                    <option value="EMPLOYMENT_PROOF">EMPLOYMENT_PROOF</option>
                  </select>
                  <input
                    type="file"
                    accept=".pdf,.jpg,.jpeg,.png"
                    onChange={(e) => setSupportFile(e.target.files?.[0] || null)}
                    className="text-xs flex-1"
                  />
                  <button
                    type="submit"
                    disabled={uploadingDoc || !supportFile}
                    className="inline-flex items-center gap-1 px-3.5 py-2 rounded-xl bg-navy-900 dark:bg-emerald-500 text-white dark:text-navy-950 text-xs font-semibold disabled:opacity-50"
                  >
                    <FileUp className="w-3.5 h-3.5" /> {uploadingDoc ? 'Uploading...' : 'Upload'}
                  </button>
                </form>
              )}
            </div>

            {/* Status History */}
            <div className="space-y-2">
              <h4 className="text-sm font-bold text-navy-900 dark:text-white">Status History</h4>
              <div className="space-y-1.5 text-xs">
                {detailApp.statusHistory?.map((h) => (
                  <div key={h.id} className="p-2.5 rounded-xl bg-slate-50 dark:bg-slate-800/40 flex justify-between gap-2">
                    <span>
                      <strong>{h.toStatus}</strong> — {h.notes}
                    </span>
                    <span className="text-slate-400 shrink-0">{new Date(h.createdAt).toLocaleString()}</span>
                  </div>
                ))}
              </div>
            </div>

            {(detailApp.status === 'PENDING' || detailApp.status === 'DOCUMENTS_REQUIRED') && (
              <button
                type="button"
                onClick={() => handleCancelApp(detailApp.id)}
                className="px-4 py-2 rounded-xl text-xs font-semibold text-rose-600 border border-rose-200 dark:border-rose-900 hover:bg-rose-50 dark:hover:bg-rose-950/30"
              >
                Cancel Application
              </button>
            )}
          </div>
        </div>
      )}
    </DashboardLayout>
  )
}
