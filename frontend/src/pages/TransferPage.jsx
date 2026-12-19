import { useEffect, useState } from 'react'
import { useNavigate, useSearchParams } from 'react-router-dom'
import toast from 'react-hot-toast'
import { CheckCircle2, Search, Send, ShieldCheck } from 'lucide-react'
import DashboardLayout from '../components/DashboardLayout'
import api, { extractErrorMessage } from '../lib/api'

function formatINR(value) {
  return new Intl.NumberFormat('en-IN', {
    style: 'currency',
    currency: 'INR',
    minimumFractionDigits: 2,
  }).format(Number(value || 0))
}

export default function TransferPage() {
  const [params] = useSearchParams()
  const navigate = useNavigate()
  const [accounts, setAccounts] = useState([])
  const [beneficiaries, setBeneficiaries] = useState([])
  const [mode, setMode] = useState(params.get('beneficiaryId') ? 'beneficiary' : 'account')
  const [sourceAccountId, setSourceAccountId] = useState('')
  const [beneficiaryId, setBeneficiaryId] = useState(params.get('beneficiaryId') || '')
  const [destinationAccountNumber, setDestinationAccountNumber] = useState(params.get('accountNumber') || '')
  const [lookupResult, setLookupResult] = useState(null)
  const [amount, setAmount] = useState('')
  const [category, setCategory] = useState('TRANSFER')
  const [description, setDescription] = useState('')
  const [step, setStep] = useState('form') // 'form' | 'confirm' | 'success'
  const [idempotencyKey, setIdempotencyKey] = useState(() => crypto.randomUUID())
  const [submitting, setSubmitting] = useState(false)
  const [receipt, setReceipt] = useState(null)

  useEffect(() => {
    Promise.all([api.get('/accounts/me'), api.get('/beneficiaries')])
      .then(([accRes, benRes]) => {
        const activeAccs = (accRes.data?.data || []).filter((a) => a.status === 'ACTIVE')
        setAccounts(activeAccs)
        if (activeAccs.length > 0) setSourceAccountId(activeAccs[0].id)
        setBeneficiaries(benRes.data?.data || [])
      })
      .catch((err) => toast.error(extractErrorMessage(err)))
  }, [])

  const resetIdempotency = () => {
    setIdempotencyKey(crypto.randomUUID())
    setReceipt(null)
    setStep('form')
  }

  const handleLookup = async () => {
    if (!destinationAccountNumber.trim()) return
    try {
      const res = await api.get(`/accounts/lookup?accountNumber=${encodeURIComponent(destinationAccountNumber.trim())}`)
      setLookupResult(res.data?.data)
      toast.success(`Verified recipient: ${res.data?.data?.accountHolderName}`)
    } catch (err) {
      setLookupResult(null)
      toast.error(extractErrorMessage(err))
    }
  }

  const handleReview = (e) => {
    e.preventDefault()
    setStep('confirm')
  }

  const handleConfirmTransfer = async () => {
    setSubmitting(true)
    try {
      const payload = {
        sourceAccountId,
        amount: Number(amount),
        category,
        description: description.trim() || 'Internal fund transfer',
        ...(mode === 'beneficiary' ? { beneficiaryId } : { destinationAccountNumber: destinationAccountNumber.trim() }),
      }

      const res = await api.post('/transactions/transfer', payload, {
        headers: { 'Idempotency-Key': idempotencyKey },
      })
      const txn = res.data?.data
      setReceipt(txn)
      setStep('success')
      toast.success(txn.idempotentReplay ? 'Idempotent replay returned' : 'Transfer completed successfully!')
      setIdempotencyKey(crypto.randomUUID())
      const accRes = await api.get('/accounts/me')
      setAccounts((accRes.data?.data || []).filter((a) => a.status === 'ACTIVE'))
    } catch (err) {
      toast.error(extractErrorMessage(err))
    } finally {
      setSubmitting(false)
    }
  }

  const selectedSource = accounts.find((a) => a.id === sourceAccountId)

  return (
    <DashboardLayout
      title="Transfer Money"
      subtitle="Execute ACID row-locked transfers with double-entry ledger and idempotency protection"
    >
      <div className="grid lg:grid-cols-12 gap-6">
        {step === 'confirm' ? (
          <div className="lg:col-span-7 bg-white dark:bg-slate-900 rounded-3xl p-6 border border-slate-200 dark:border-slate-800 shadow-card space-y-5">
            <h2 className="text-lg font-bold text-navy-900 dark:text-white">Review &amp; Confirm Transfer</h2>
            <div className="rounded-2xl bg-slate-50 dark:bg-slate-800/50 p-4 space-y-2.5 text-sm">
              <div className="flex justify-between">
                <span className="text-slate-500">From Account</span>
                <span className="font-mono font-semibold">{selectedSource?.accountNumber}</span>
              </div>
              <div className="flex justify-between">
                <span className="text-slate-500">Recipient</span>
                <span className="font-mono font-semibold">
                  {mode === 'beneficiary'
                    ? beneficiaries.find((b) => b.id === beneficiaryId)?.accountNumber
                    : destinationAccountNumber}
                </span>
              </div>
              <div className="flex justify-between">
                <span className="text-slate-500">Amount</span>
                <span className="font-extrabold text-emerald-600">{formatINR(amount)}</span>
              </div>
              <div className="flex justify-between">
                <span className="text-slate-500">Description</span>
                <span>{description || 'Internal fund transfer'}</span>
              </div>
            </div>
            <div className="flex gap-3">
              <button
                type="button"
                onClick={() => setStep('form')}
                className="flex-1 py-3 rounded-xl border border-slate-200 dark:border-slate-700 text-sm font-semibold"
              >
                Edit Details
              </button>
              <button
                type="button"
                disabled={submitting}
                onClick={handleConfirmTransfer}
                className="flex-1 py-3 rounded-xl bg-navy-900 dark:bg-emerald-500 text-white dark:text-navy-950 font-semibold text-sm"
              >
                {submitting ? 'Executing ACID Transfer...' : 'Confirm & Send'}
              </button>
            </div>
          </div>
        ) : step === 'success' && receipt ? (
          <div className="lg:col-span-7 bg-white dark:bg-slate-900 rounded-3xl p-6 border border-emerald-200 dark:border-emerald-800 shadow-card space-y-5">
            <div className="flex items-center gap-2 text-emerald-600 font-bold text-lg">
              <CheckCircle2 className="w-6 h-6" /> Transaction Successful
            </div>
            <div className="rounded-2xl bg-emerald-50/70 dark:bg-emerald-950/30 p-4 space-y-2 text-sm">
              <div className="flex justify-between">
                <span className="text-slate-500">Reference #</span>
                <span className="font-mono font-bold">{receipt.referenceNumber}</span>
              </div>
              <div className="flex justify-between">
                <span className="text-slate-500">Amount Transferred</span>
                <span className="font-extrabold">{formatINR(receipt.amount)}</span>
              </div>
              <div className="flex justify-between">
                <span className="text-slate-500">From → To</span>
                <span className="font-mono text-xs">{receipt.sourceAccountNumber} → {receipt.destinationAccountNumber}</span>
              </div>
              <div className="flex justify-between">
                <span className="text-slate-500">Status</span>
                <span className="font-semibold text-emerald-600">{receipt.status}</span>
              </div>
            </div>
            <div className="flex gap-3">
              <button
                type="button"
                onClick={resetIdempotency}
                className="flex-1 py-2.5 rounded-xl bg-navy-900 dark:bg-emerald-500 text-white dark:text-navy-950 text-sm font-semibold"
              >
                New Transfer
              </button>
              <button
                type="button"
                onClick={() => navigate('/dashboard/transactions')}
                className="flex-1 py-2.5 rounded-xl border border-slate-200 dark:border-slate-700 text-sm font-semibold"
              >
                Transaction History
              </button>
            </div>
          </div>
        ) : (
        <form
          onSubmit={handleReview}
          className="lg:col-span-7 bg-white dark:bg-slate-900 rounded-3xl p-6 border border-slate-200 dark:border-slate-800 shadow-card space-y-5"
        >
          <div className="flex gap-2 p-1 rounded-2xl bg-slate-100 dark:bg-slate-800">
            {[
              { id: 'account', label: 'Account Number' },
              { id: 'beneficiary', label: 'Saved Beneficiary' },
              { id: 'own', label: 'Own Account' },
            ].map((tab) => (
              <button
                key={tab.id}
                type="button"
                onClick={() => {
                  setMode(tab.id)
                  setLookupResult(null)
                  resetIdempotency()
                }}
                className={`flex-1 py-2 rounded-xl text-xs font-semibold transition ${
                  mode === tab.id
                    ? 'bg-white dark:bg-slate-900 text-navy-900 dark:text-white shadow-sm'
                    : 'text-slate-500'
                }`}
              >
                {tab.label}
              </button>
            ))}
          </div>

          <div>
            <label className="block text-xs font-medium text-slate-500 mb-1.5">From Account</label>
            <select
              required
              value={sourceAccountId}
              onChange={(e) => {
                setSourceAccountId(e.target.value)
                resetIdempotency()
              }}
              className="w-full px-3.5 py-2.5 rounded-xl border border-slate-200 dark:border-slate-700 bg-white dark:bg-slate-950 text-sm"
            >
              {accounts.length === 0 && <option value="">No active accounts available</option>}
              {accounts.map((a) => (
                <option key={a.id} value={a.id}>
                  {a.accountType} · {a.accountNumber} ({formatINR(a.balance)})
                </option>
              ))}
            </select>
            {selectedSource && (
              <p className="text-[11px] text-slate-400 mt-1">
                Available: {formatINR(selectedSource.balance)} · Daily Limit: {formatINR(selectedSource.dailyTransferLimit)}
              </p>
            )}
          </div>

          {mode === 'beneficiary' && (
            <div>
              <label className="block text-xs font-medium text-slate-500 mb-1.5">Select Beneficiary</label>
              <select
                required
                value={beneficiaryId}
                onChange={(e) => {
                  setBeneficiaryId(e.target.value)
                  resetIdempotency()
                }}
                className="w-full px-3.5 py-2.5 rounded-xl border border-slate-200 dark:border-slate-700 bg-white dark:bg-slate-950 text-sm"
              >
                <option value="">Choose a saved beneficiary...</option>
                {beneficiaries.map((b) => (
                  <option key={b.id} value={b.id}>
                    {b.beneficiaryName} ({b.accountNumber}) — {b.targetAccountStatus}
                  </option>
                ))}
              </select>
            </div>
          )}

          {mode === 'own' && (
            <div>
              <label className="block text-xs font-medium text-slate-500 mb-1.5">Destination Own Account</label>
              <select
                required
                value={destinationAccountNumber}
                onChange={(e) => {
                  setDestinationAccountNumber(e.target.value)
                  resetIdempotency()
                }}
                className="w-full px-3.5 py-2.5 rounded-xl border border-slate-200 dark:border-slate-700 bg-white dark:bg-slate-950 text-sm"
              >
                <option value="">Choose destination account...</option>
                {accounts
                  .filter((a) => a.id !== sourceAccountId)
                  .map((a) => (
                    <option key={a.id} value={a.accountNumber}>
                      {a.accountType} · {a.accountNumber} ({formatINR(a.balance)})
                    </option>
                  ))}
              </select>
            </div>
          )}

          {mode === 'account' && (
            <div>
              <label className="block text-xs font-medium text-slate-500 mb-1.5">Destination Account Number</label>
              <div className="flex gap-2">
                <input
                  required
                  value={destinationAccountNumber}
                  onChange={(e) => {
                    setDestinationAccountNumber(e.target.value)
                    setLookupResult(null)
                    resetIdempotency()
                  }}
                  placeholder="e.g. 4010..."
                  className="flex-1 px-3.5 py-2.5 rounded-xl border border-slate-200 dark:border-slate-700 bg-transparent text-sm font-mono"
                />
                <button
                  type="button"
                  onClick={handleLookup}
                  className="px-4 py-2.5 rounded-xl border border-slate-200 dark:border-slate-700 text-xs font-semibold inline-flex items-center gap-1.5 hover:bg-slate-50 dark:hover:bg-slate-800"
                >
                  <Search className="w-3.5 h-3.5" /> Verify
                </button>
              </div>
              {lookupResult && (
                <p className="mt-1.5 text-xs text-emerald-600 font-medium">
                  Verified: {lookupResult.accountHolderName} ({lookupResult.accountType} · {lookupResult.ifscCode})
                </p>
              )}
            </div>
          )}

          <div className="grid sm:grid-cols-2 gap-4">
            <div>
              <label className="block text-xs font-medium text-slate-500 mb-1.5">Amount (INR)</label>
              <input
                type="number"
                min="1"
                max="1000000"
                step="0.01"
                required
                value={amount}
                onChange={(e) => {
                  setAmount(e.target.value)
                  resetIdempotency()
                }}
                placeholder="5000.00"
                className="w-full px-3.5 py-2.5 rounded-xl border border-slate-200 dark:border-slate-700 bg-transparent text-sm font-semibold"
              />
            </div>
            <div>
              <label className="block text-xs font-medium text-slate-500 mb-1.5">Category</label>
              <select
                value={category}
                onChange={(e) => setCategory(e.target.value)}
                className="w-full px-3.5 py-2.5 rounded-xl border border-slate-200 dark:border-slate-700 bg-white dark:bg-slate-950 text-sm"
              >
                <option value="TRANSFER">TRANSFER</option>
                <option value="RENT">RENT</option>
                <option value="UTILITIES">UTILITIES</option>
                <option value="SHOPPING">SHOPPING</option>
                <option value="FAMILY">FAMILY</option>
              </select>
            </div>
          </div>

          <div>
            <label className="block text-xs font-medium text-slate-500 mb-1.5">Description</label>
            <input
              maxLength={255}
              value={description}
              onChange={(e) => setDescription(e.target.value)}
              placeholder="e.g. Monthly rent payment"
              className="w-full px-3.5 py-2.5 rounded-xl border border-slate-200 dark:border-slate-700 bg-transparent text-sm"
            />
          </div>

          <button
            type="submit"
            disabled={submitting || accounts.length === 0}
            className="w-full py-3 rounded-xl bg-navy-900 hover:bg-navy-800 dark:bg-emerald-500 dark:hover:bg-emerald-600 text-white dark:text-navy-950 font-semibold text-sm inline-flex items-center justify-center gap-2 transition disabled:opacity-50"
          >
            <Send className="w-4 h-4" />
            Review Transfer Details
          </button>
        </form>
        )}

        {/* Right Info / Receipt */}
        <div className="lg:col-span-5 space-y-5">
          <div className="bg-white dark:bg-slate-900 rounded-3xl p-6 border border-slate-200 dark:border-slate-800 shadow-card space-y-3">
            <div className="flex items-center gap-2 text-emerald-600 font-bold text-sm">
              <ShieldCheck className="w-5 h-5" /> Transaction Integrity
            </div>
            <ul className="text-xs text-slate-600 dark:text-slate-400 space-y-2 list-disc pl-4">
              <li>Pessimistic row locking (`SELECT FOR UPDATE`) prevents concurrent race conditions.</li>
              <li>Idempotency Key (`{idempotencyKey.slice(0, 8)}...`) blocks accidental duplicate debits.</li>
              <li>Balanced DEBIT &amp; CREDIT entries are written atomically to `ledger_entries`.</li>
            </ul>
          </div>

          {receipt && (
            <div className="bg-emerald-50 dark:bg-emerald-950/30 rounded-3xl p-6 border border-emerald-200 dark:border-emerald-800 space-y-3">
              <div className="flex items-center gap-2 text-emerald-700 dark:text-emerald-300 font-bold">
                <CheckCircle2 className="w-5 h-5" /> Transfer Receipt
              </div>
              <div className="text-xs space-y-1.5 text-slate-700 dark:text-slate-200">
                <p><strong>Reference:</strong> <span className="font-mono">{receipt.referenceNumber}</span></p>
                <p><strong>Amount:</strong> {formatINR(receipt.amount)}</p>
                <p><strong>From:</strong> <span className="font-mono">{receipt.sourceAccountNumber}</span></p>
                <p><strong>To:</strong> <span className="font-mono">{receipt.destinationAccountNumber}</span></p>
                <p><strong>Status:</strong> {receipt.status}</p>
              </div>
              <button
                type="button"
                onClick={() => navigate('/dashboard/transactions')}
                className="text-xs font-semibold text-emerald-700 dark:text-emerald-300 hover:underline"
              >
                View in Transaction History →
              </button>
            </div>
          )}
        </div>
      </div>
    </DashboardLayout>
  )
}
