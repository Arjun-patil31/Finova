import { useCallback, useEffect, useState } from 'react'
import toast from 'react-hot-toast'
import { CreditCard, Landmark, PiggyBank, Plus, ShieldAlert, Unlock } from 'lucide-react'
import DashboardLayout from '../components/DashboardLayout'
import api, { extractErrorMessage } from '../lib/api'

function formatINR(value) {
  return new Intl.NumberFormat('en-IN', {
    style: 'currency',
    currency: 'INR',
    minimumFractionDigits: 2,
  }).format(Number(value || 0))
}

export default function GoalsAndDepositsPage() {
  const [tab, setTab] = useState('goals') // 'goals' | 'fds' | 'cards'
  const [accounts, setAccounts] = useState([])
  const [goals, setGoals] = useState([])
  const [fds, setFds] = useState([])
  const [cards, setCards] = useState([])
  const [loading, setLoading] = useState(true)

  const [goalForm, setGoalForm] = useState({ goalName: '', targetAmount: '50000', linkedAccountId: '', targetDate: '' })
  const [contributeAmt, setContributeAmt] = useState('2500')
  const [fdForm, setFdForm] = useState({ accountId: '', principalAmount: '25000', tenureMonths: '12' })
  const [cardAccountId, setCardAccountId] = useState('')

  const loadAll = useCallback(async () => {
    setLoading(true)
    try {
      const [accRes, goalRes, fdRes, cardRes] = await Promise.all([
        api.get('/accounts/me'),
        api.get('/goals/me'),
        api.get('/fixed-deposits/me'),
        api.get('/cards/me'),
      ])
      const active = (accRes.data?.data || []).filter((a) => a.status === 'ACTIVE')
      setAccounts(active)
      setGoals(goalRes.data?.data || [])
      setFds(fdRes.data?.data || [])
      setCards(cardRes.data?.data || [])
      if (active.length > 0) {
        setGoalForm((p) => ({ ...p, linkedAccountId: p.linkedAccountId || active[0].id }))
        setFdForm((p) => ({ ...p, accountId: p.accountId || active[0].id }))
        setCardAccountId((p) => p || active[0].id)
      }
    } catch (err) {
      toast.error(extractErrorMessage(err))
    } finally {
      setLoading(false)
    }
  }, [])

  useEffect(() => {
    loadAll()
  }, [loadAll])

  const handleCreateGoal = async (e) => {
    e.preventDefault()
    try {
      await api.post('/goals', {
        goalName: goalForm.goalName,
        targetAmount: Number(goalForm.targetAmount),
        linkedAccountId: goalForm.linkedAccountId || null,
        targetDate: goalForm.targetDate || null,
      })
      toast.success('Savings goal created!')
      setGoalForm((p) => ({ ...p, goalName: '' }))
      loadAll()
    } catch (err) {
      toast.error(extractErrorMessage(err))
    }
  }

  const handleContributeGoal = async (goalId) => {
    const accId = goalForm.linkedAccountId || accounts[0]?.id
    if (!accId) return toast.error('Select an active bank account')
    try {
      await api.post(`/goals/${goalId}/contribute`, { accountId: accId, amount: Number(contributeAmt) })
      toast.success('Contribution added!')
      loadAll()
    } catch (err) {
      toast.error(extractErrorMessage(err))
    }
  }

  const handleRedeemGoal = async (goalId) => {
    const accId = goalForm.linkedAccountId || accounts[0]?.id
    try {
      await api.post(`/goals/${goalId}/redeem${accId ? '?accountId=' + accId : ''}`)
      toast.success('Goal funds returned to bank account!')
      loadAll()
    } catch (err) {
      toast.error(extractErrorMessage(err))
    }
  }

  const handleOpenFd = async (e) => {
    e.preventDefault()
    try {
      await api.post('/fixed-deposits', {
        accountId: fdForm.accountId,
        principalAmount: Number(fdForm.principalAmount),
        tenureMonths: Number(fdForm.tenureMonths),
      })
      toast.success('Simulated Fixed Deposit booked!')
      loadAll()
    } catch (err) {
      toast.error(extractErrorMessage(err))
    }
  }

  const handleLiquidateFd = async (fdId) => {
    try {
      await api.post(`/fixed-deposits/${fdId}/liquidate`)
      toast.success('Fixed Deposit settled to bank account!')
      loadAll()
    } catch (err) {
      toast.error(extractErrorMessage(err))
    }
  }

  const handleIssueCard = async () => {
    if (!cardAccountId) return
    try {
      await api.post('/cards/issue', { accountId: cardAccountId })
      toast.success('Simulated virtual card profile ready!')
      loadAll()
    } catch (err) {
      toast.error(extractErrorMessage(err))
    }
  }

  const toggleCardControl = async (card, field) => {
    try {
      await api.patch(`/cards/${card.id}/controls`, {
        onlinePaymentsEnabled: field === 'onlinePaymentsEnabled' ? !card.onlinePaymentsEnabled : card.onlinePaymentsEnabled,
        internationalEnabled: field === 'internationalEnabled' ? !card.internationalEnabled : card.internationalEnabled,
        contactlessEnabled: field === 'contactlessEnabled' ? !card.contactlessEnabled : card.contactlessEnabled,
        frozen: field === 'frozen' ? !card.frozen : card.frozen,
        dailyLimit: card.dailyLimit,
      })
      toast.success('Virtual card controls updated!')
      loadAll()
    } catch (err) {
      toast.error(extractErrorMessage(err))
    }
  }

  return (
    <DashboardLayout
      title="Savings Goals, Fixed Deposits & Virtual Cards"
      subtitle="Simulated personal savings targets, quarterly-compounded FDs, and debit card controls"
    >
      <div className="space-y-6">
        <div className="inline-flex p-1.5 rounded-2xl bg-slate-200/70 dark:bg-slate-800 gap-1">
          {[
            { id: 'goals', label: `Savings Goals (${goals.length})`, icon: PiggyBank },
            { id: 'fds', label: `Fixed Deposits (${fds.length})`, icon: Landmark },
            { id: 'cards', label: `Virtual Cards (${cards.length})`, icon: CreditCard },
          ].map((t) => {
            const Icon = t.icon
            return (
              <button
                key={t.id}
                type="button"
                onClick={() => setTab(t.id)}
                className={`px-4 py-2 rounded-xl text-xs font-semibold inline-flex items-center gap-1.5 transition ${
                  tab === t.id
                    ? 'bg-white dark:bg-slate-900 text-navy-900 dark:text-white shadow-sm'
                    : 'text-slate-600 dark:text-slate-400'
                }`}
              >
                <Icon className="w-3.5 h-3.5 text-emerald-500" /> {t.label}
              </button>
            )
          })}
        </div>

        {tab === 'goals' && (
          <div className="grid lg:grid-cols-12 gap-6">
            <form
              onSubmit={handleCreateGoal}
              className="lg:col-span-4 bg-white dark:bg-slate-900 rounded-3xl p-6 border border-slate-200 dark:border-slate-800 shadow-card space-y-4 h-fit"
            >
              <h2 className="text-base font-bold text-navy-900 dark:text-white">New Savings Goal</h2>
              <div>
                <label className="text-xs text-slate-500 block mb-1">Goal Name</label>
                <input
                  required
                  value={goalForm.goalName}
                  onChange={(e) => setGoalForm({ ...goalForm, goalName: e.target.value })}
                  placeholder="e.g., Vacation or Emergency Fund"
                  className="w-full px-3 py-2 rounded-xl border border-slate-200 dark:border-slate-700 bg-transparent text-xs"
                />
              </div>
              <div>
                <label className="text-xs text-slate-500 block mb-1">Target Amount (INR)</label>
                <input
                  type="number"
                  min="100"
                  required
                  value={goalForm.targetAmount}
                  onChange={(e) => setGoalForm({ ...goalForm, targetAmount: e.target.value })}
                  className="w-full px-3 py-2 rounded-xl border border-slate-200 dark:border-slate-700 bg-transparent text-xs"
                />
              </div>
              <div>
                <label className="text-xs text-slate-500 block mb-1">Funding Account</label>
                <select
                  value={goalForm.linkedAccountId}
                  onChange={(e) => setGoalForm({ ...goalForm, linkedAccountId: e.target.value })}
                  className="w-full px-3 py-2 rounded-xl border border-slate-200 dark:border-slate-700 bg-transparent text-xs"
                >
                  {accounts.map((a) => (
                    <option key={a.id} value={a.id}>
                      {a.accountType} · {a.accountNumber} ({formatINR(a.balance)})
                    </option>
                  ))}
                </select>
              </div>
              <div>
                <label className="text-xs text-slate-500 block mb-1">Contribution Quick Amount</label>
                <input
                  type="number"
                  min="10"
                  value={contributeAmt}
                  onChange={(e) => setContributeAmt(e.target.value)}
                  className="w-full px-3 py-2 rounded-xl border border-slate-200 dark:border-slate-700 bg-transparent text-xs"
                />
              </div>
              <button
                type="submit"
                className="w-full py-2.5 rounded-xl bg-navy-900 dark:bg-emerald-500 text-white dark:text-navy-950 text-xs font-bold inline-flex items-center justify-center gap-1"
              >
                <Plus className="w-4 h-4" /> Create Goal
              </button>
            </form>

            <div className="lg:col-span-8 grid sm:grid-cols-2 gap-4">
              {loading ? (
                <div className="h-36 bg-slate-200/70 dark:bg-slate-800 rounded-3xl animate-pulse" />
              ) : goals.length === 0 ? (
                <div className="sm:col-span-2 bg-white dark:bg-slate-900 rounded-3xl p-8 text-center text-xs text-slate-500 border border-slate-200 dark:border-slate-800">
                  No savings goals yet. Create your first goal to get started.
                </div>
              ) : (
                goals.map((g) => {
                  const pct = Math.min(100, Math.round((Number(g.savedAmount) / Number(g.targetAmount)) * 100))
                  return (
                    <div
                      key={g.id}
                      className="bg-white dark:bg-slate-900 rounded-3xl p-5 border border-slate-200 dark:border-slate-800 shadow-card space-y-3"
                    >
                      <div className="flex justify-between items-center">
                        <h3 className="font-bold text-sm text-navy-900 dark:text-white">{g.goalName}</h3>
                        <span className="px-2 py-0.5 rounded-full bg-emerald-500/15 text-emerald-600 text-[10px] font-bold">
                          {g.status}
                        </span>
                      </div>
                      <p className="text-xs text-slate-500">
                        <strong className="text-base text-navy-900 dark:text-white">{formatINR(g.savedAmount)}</strong> /{' '}
                        {formatINR(g.targetAmount)} ({pct}%)
                      </p>
                      <div className="h-2 rounded-full bg-slate-100 dark:bg-slate-800 overflow-hidden">
                        <div className="h-full bg-emerald-500 rounded-full" style={{ width: `${pct}%` }} />
                      </div>
                      {g.status !== 'CANCELLED' && (
                        <div className="flex gap-2 pt-2">
                          {g.status === 'ACTIVE' && (
                            <button
                              type="button"
                              onClick={() => handleContributeGoal(g.id)}
                              className="flex-1 py-2 rounded-xl bg-emerald-500 text-navy-950 text-xs font-bold"
                            >
                              + Add {formatINR(contributeAmt)}
                            </button>
                          )}
                          {Number(g.savedAmount) > 0 && (
                            <button
                              type="button"
                              onClick={() => handleRedeemGoal(g.id)}
                              className="px-3 py-2 rounded-xl border border-slate-200 dark:border-slate-700 text-xs font-semibold"
                            >
                              Redeem
                            </button>
                          )}
                        </div>
                      )}
                    </div>
                  )
                })
              )}
            </div>
          </div>
        )}

        {tab === 'fds' && (
          <div className="grid lg:grid-cols-12 gap-6">
            <form
              onSubmit={handleOpenFd}
              className="lg:col-span-4 bg-white dark:bg-slate-900 rounded-3xl p-6 border border-slate-200 dark:border-slate-800 shadow-card space-y-4 h-fit"
            >
              <h2 className="text-base font-bold text-navy-900 dark:text-white">Book Simulated Fixed Deposit</h2>
              <div>
                <label className="text-xs text-slate-500 block mb-1">Source Account</label>
                <select
                  value={fdForm.accountId}
                  onChange={(e) => setFdForm({ ...fdForm, accountId: e.target.value })}
                  className="w-full px-3 py-2 rounded-xl border border-slate-200 dark:border-slate-700 bg-transparent text-xs"
                >
                  {accounts.map((a) => (
                    <option key={a.id} value={a.id}>
                      {a.accountType} · {a.accountNumber} ({formatINR(a.balance)})
                    </option>
                  ))}
                </select>
              </div>
              <div>
                <label className="text-xs text-slate-500 block mb-1">Principal Amount (INR)</label>
                <input
                  type="number"
                  min="1000"
                  required
                  value={fdForm.principalAmount}
                  onChange={(e) => setFdForm({ ...fdForm, principalAmount: e.target.value })}
                  className="w-full px-3 py-2 rounded-xl border border-slate-200 dark:border-slate-700 bg-transparent text-xs"
                />
              </div>
              <div>
                <label className="text-xs text-slate-500 block mb-1">Tenure (Months)</label>
                <select
                  value={fdForm.tenureMonths}
                  onChange={(e) => setFdForm({ ...fdForm, tenureMonths: e.target.value })}
                  className="w-full px-3 py-2 rounded-xl border border-slate-200 dark:border-slate-700 bg-transparent text-xs"
                >
                  <option value="6">6 Months (6.25% p.a.)</option>
                  <option value="12">12 Months (6.85% p.a.)</option>
                  <option value="24">24 Months (7.10% p.a.)</option>
                  <option value="36">36 Months (7.35% p.a.)</option>
                </select>
              </div>
              <button
                type="submit"
                className="w-full py-2.5 rounded-xl bg-navy-900 dark:bg-emerald-500 text-white dark:text-navy-950 text-xs font-bold"
              >
                Book Simulated FD
              </button>
            </form>

            <div className="lg:col-span-8 space-y-3">
              {fds.length === 0 ? (
                <div className="bg-white dark:bg-slate-900 rounded-3xl p-8 text-center text-xs text-slate-500 border border-slate-200 dark:border-slate-800">
                  No Fixed Deposits booked yet.
                </div>
              ) : (
                fds.map((fd) => (
                  <div
                    key={fd.id}
                    className="bg-white dark:bg-slate-900 rounded-2xl p-5 border border-slate-200 dark:border-slate-800 shadow-card flex flex-wrap items-center justify-between gap-4"
                  >
                    <div>
                      <span className="font-mono text-xs font-bold">{fd.fdNumber}</span>
                      <p className="text-sm font-bold text-navy-900 dark:text-white mt-0.5">
                        {formatINR(fd.principalAmount)} @ {fd.annualInterestRate}% for {fd.tenureMonths}m
                      </p>
                      <p className="text-xs text-slate-500">
                        Maturity: <strong>{formatINR(fd.maturityAmount)}</strong> on {fd.maturityDate} · Status:{' '}
                        <strong>{fd.status}</strong>
                      </p>
                    </div>
                    {fd.status === 'ACTIVE' && (
                      <button
                        type="button"
                        onClick={() => handleLiquidateFd(fd.id)}
                        className="px-4 py-2 rounded-xl border border-slate-200 dark:border-slate-700 text-xs font-semibold hover:bg-slate-50 dark:hover:bg-slate-800"
                      >
                        Premature Close / Liquidate
                      </button>
                    )}
                  </div>
                ))
              )}
            </div>
          </div>
        )}

        {tab === 'cards' && (
          <div className="space-y-4">
            <div className="bg-white dark:bg-slate-900 rounded-2xl p-5 border border-slate-200 dark:border-slate-800 shadow-card flex flex-wrap items-center justify-between gap-3">
              <div>
                <h2 className="text-sm font-bold text-navy-900 dark:text-white">
                  Simulated Virtual Debit Card Controls (No Real Card Network)
                </h2>
                <p className="text-xs text-slate-500">Issue or toggle controls for an active bank account</p>
              </div>
              <div className="flex items-center gap-2">
                <select
                  value={cardAccountId}
                  onChange={(e) => setCardAccountId(e.target.value)}
                  className="px-3 py-2 rounded-xl border border-slate-200 dark:border-slate-700 bg-transparent text-xs"
                >
                  {accounts.map((a) => (
                    <option key={a.id} value={a.id}>
                      {a.accountNumber}
                    </option>
                  ))}
                </select>
                <button
                  type="button"
                  onClick={handleIssueCard}
                  className="px-4 py-2 rounded-xl bg-navy-900 dark:bg-emerald-500 text-white dark:text-navy-950 text-xs font-bold"
                >
                  Issue / View Card
                </button>
              </div>
            </div>

            <div className="grid md:grid-cols-2 gap-4">
              {cards.map((c) => (
                <div
                  key={c.id}
                  className="bg-white dark:bg-slate-900 rounded-3xl p-6 border border-slate-200 dark:border-slate-800 shadow-card space-y-4"
                >
                  <div className="rounded-2xl p-5 text-white bg-gradient-to-br from-navy-900 via-navy-800 to-emerald-800">
                    <div className="flex justify-between text-xs opacity-80">
                      <span>FINOVA VIRTUAL DEBIT</span>
                      <span>{c.frozen ? 'FROZEN' : 'ACTIVE'}</span>
                    </div>
                    <p className="mt-4 text-xl font-mono font-bold tracking-wider">{c.maskedCardNumber}</p>
                    <div className="mt-4 flex justify-between text-xs opacity-90">
                      <span>{c.cardHolderName}</span>
                      <span>EXP {c.expiryMonthYear}</span>
                    </div>
                  </div>

                  <div className="grid grid-cols-2 gap-2 text-xs">
                    {[
                      { key: 'onlinePaymentsEnabled', label: 'Online Payments' },
                      { key: 'contactlessEnabled', label: 'Contactless Tap' },
                      { key: 'internationalEnabled', label: 'International' },
                    ].map((ctrl) => (
                      <button
                        key={ctrl.key}
                        type="button"
                        onClick={() => toggleCardControl(c, ctrl.key)}
                        className={`px-3 py-2 rounded-xl font-semibold border transition ${
                          c[ctrl.key]
                            ? 'bg-emerald-500/15 border-emerald-500/40 text-emerald-600'
                            : 'bg-slate-50 dark:bg-slate-800 border-slate-200 dark:border-slate-700 text-slate-500'
                        }`}
                      >
                        {ctrl.label}: {c[ctrl.key] ? 'ON' : 'OFF'}
                      </button>
                    ))}
                    <button
                      type="button"
                      onClick={() => toggleCardControl(c, 'frozen')}
                      className={`px-3 py-2 rounded-xl font-semibold inline-flex items-center justify-center gap-1 ${
                        c.frozen ? 'bg-rose-500/15 text-rose-600' : 'bg-slate-100 dark:bg-slate-800 text-navy-900 dark:text-white'
                      }`}
                    >
                      {c.frozen ? <Unlock className="w-3.5 h-3.5" /> : <ShieldAlert className="w-3.5 h-3.5" />}
                      {c.frozen ? 'Unfreeze Card' : 'Freeze Card'}
                    </button>
                  </div>
                </div>
              ))}
            </div>
          </div>
        )}
      </div>
    </DashboardLayout>
  )
}
