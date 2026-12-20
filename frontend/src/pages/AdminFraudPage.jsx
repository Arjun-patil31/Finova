import { useCallback, useEffect, useState } from 'react'
import toast from 'react-hot-toast'
import { CheckCircle2, ShieldAlert, X } from 'lucide-react'
import DashboardLayout from '../components/DashboardLayout'
import api, { extractErrorMessage } from '../lib/api'

function severityBadge(sev) {
  if (sev === 'HIGH') return 'bg-rose-500/15 text-rose-600'
  if (sev === 'MEDIUM') return 'bg-amber-500/15 text-amber-600'
  return 'bg-slate-100 dark:bg-slate-800 text-slate-600 dark:text-slate-300'
}

export default function AdminFraudPage() {
  const [alerts, setAlerts] = useState([])
  const [statusFilter, setStatusFilter] = useState('')
  const [severityFilter, setSeverityFilter] = useState('')
  const [loading, setLoading] = useState(true)
  const [selected, setSelected] = useState(null)
  const [nextStatus, setNextStatus] = useState('RESOLVED_SUSPICIOUS')
  const [notes, setNotes] = useState('')
  const [saving, setSaving] = useState(false)

  const loadAlerts = useCallback(async () => {
    setLoading(true)
    try {
      const p = new URLSearchParams({ page: '0', size: '30' })
      if (statusFilter) p.set('status', statusFilter)
      if (severityFilter) p.set('severity', severityFilter)
      const res = await api.get(`/fraud/alerts?${p.toString()}`)
      setAlerts(res.data?.data?.content || [])
    } catch (err) {
      toast.error(extractErrorMessage(err))
    } finally {
      setLoading(false)
    }
  }, [statusFilter, severityFilter])

  useEffect(() => {
    loadAlerts()
  }, [loadAlerts])

  const handleResolve = async (e) => {
    e.preventDefault()
    if (!selected) return
    setSaving(true)
    try {
      await api.patch(`/fraud/alerts/${selected.id}/resolve`, {
        status: nextStatus,
        resolutionNotes: notes,
      })
      toast.success('Fraud alert updated!')
      setSelected(null)
      setNotes('')
      loadAlerts()
    } catch (err) {
      toast.error(extractErrorMessage(err))
    } finally {
      setSaving(false)
    }
  }

  return (
    <DashboardLayout
      title="Fraud & Suspicious Activity Monitoring"
      subtitle="Review rule-based transaction & security alerts and distinguish suspicious activity from confirmed fraud"
    >
      <div className="bg-white dark:bg-slate-900 rounded-2xl border border-slate-200 dark:border-slate-800 shadow-card overflow-hidden">
        <div className="p-5 border-b border-slate-200 dark:border-slate-800 flex flex-wrap items-center justify-between gap-3">
          <h2 className="text-base font-bold text-navy-900 dark:text-white flex items-center gap-2">
            <ShieldAlert className="w-4 h-4 text-rose-500" /> Alert Queue ({alerts.length})
          </h2>
          <div className="flex gap-2">
            <select
              value={severityFilter}
              onChange={(e) => setSeverityFilter(e.target.value)}
              className="px-3 py-2 rounded-xl border border-slate-200 dark:border-slate-700 bg-transparent text-xs"
            >
              <option value="">All Severities</option>
              <option value="HIGH">HIGH</option>
              <option value="MEDIUM">MEDIUM</option>
              <option value="LOW">LOW</option>
            </select>
            <select
              value={statusFilter}
              onChange={(e) => setStatusFilter(e.target.value)}
              className="px-3 py-2 rounded-xl border border-slate-200 dark:border-slate-700 bg-transparent text-xs"
            >
              <option value="">All Statuses</option>
              <option value="OPEN">OPEN</option>
              <option value="UNDER_REVIEW">UNDER_REVIEW</option>
              <option value="RESOLVED_SUSPICIOUS">RESOLVED_SUSPICIOUS</option>
              <option value="CONFIRMED_FRAUD">CONFIRMED_FRAUD</option>
              <option value="DISMISSED">DISMISSED</option>
            </select>
          </div>
        </div>

        <div className="overflow-x-auto">
          <table className="w-full text-left text-xs sm:text-sm">
            <thead className="bg-slate-50 dark:bg-slate-800/50 text-slate-500 border-b border-slate-200 dark:border-slate-800">
              <tr>
                <th className="py-3 px-4 font-semibold">Alert Ref</th>
                <th className="py-3 px-4 font-semibold">Rule / Severity</th>
                <th className="py-3 px-4 font-semibold">User</th>
                <th className="py-3 px-4 font-semibold">Reason</th>
                <th className="py-3 px-4 font-semibold">Status</th>
                <th className="py-3 px-4 font-semibold text-right">Action</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100 dark:divide-slate-800">
              {loading ? (
                <tr><td colSpan={6} className="py-10 text-center text-slate-400">Loading fraud alerts...</td></tr>
              ) : alerts.length === 0 ? (
                <tr><td colSpan={6} className="py-10 text-center text-slate-500">No fraud alerts match your filter.</td></tr>
              ) : (
                alerts.map((a) => (
                  <tr key={a.id}>
                    <td className="py-3 px-4 font-mono text-xs font-bold">{a.alertReference}</td>
                    <td className="py-3 px-4 space-y-1">
                      <span className="block font-semibold text-xs">{a.ruleCode}</span>
                      <span className={`inline-block px-2 py-0.5 rounded-full text-[10px] font-bold ${severityBadge(a.severity)}`}>
                        {a.severity}
                      </span>
                    </td>
                    <td className="py-3 px-4 text-xs">
                      <span className="block font-semibold">{a.userFullName || 'System'}</span>
                      <span className="text-slate-400">{a.userEmail || ''}</span>
                    </td>
                    <td className="py-3 px-4 text-xs max-w-md">{a.reason}</td>
                    <td className="py-3 px-4">
                      <span className="px-2 py-0.5 rounded-full bg-slate-100 dark:bg-slate-800 text-[10px] font-semibold">
                        {a.status}
                      </span>
                    </td>
                    <td className="py-3 px-4 text-right">
                      <button
                        type="button"
                        onClick={() => {
                          setSelected(a)
                          setNextStatus(a.status === 'OPEN' ? 'RESOLVED_SUSPICIOUS' : a.status)
                          setNotes(a.resolutionNotes || '')
                        }}
                        className="inline-flex items-center gap-1 text-xs font-semibold text-emerald-600 hover:underline"
                      >
                        <CheckCircle2 className="w-3.5 h-3.5" /> Review
                      </button>
                    </td>
                  </tr>
                ))
              )}
            </tbody>
          </table>
        </div>
      </div>

      {selected && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-950/60 p-4">
          <form
            onSubmit={handleResolve}
            className="w-full max-w-md bg-white dark:bg-slate-900 rounded-3xl p-6 border border-slate-200 dark:border-slate-800 space-y-4"
          >
            <div className="flex justify-between items-center">
              <h3 className="text-base font-bold text-navy-900 dark:text-white">
                Resolve Alert {selected.alertReference}
              </h3>
              <button type="button" onClick={() => setSelected(null)}>
                <X className="w-5 h-5 text-slate-400" />
              </button>
            </div>
            <p className="text-xs text-slate-500">{selected.reason}</p>
            <div>
              <label className="text-xs text-slate-500 block mb-1">Classification Status</label>
              <select
                value={nextStatus}
                onChange={(e) => setNextStatus(e.target.value)}
                className="w-full px-3 py-2 rounded-xl border border-slate-200 dark:border-slate-700 bg-transparent text-xs"
              >
                <option value="UNDER_REVIEW">UNDER_REVIEW</option>
                <option value="RESOLVED_SUSPICIOUS">RESOLVED_SUSPICIOUS (False positive / Benign)</option>
                <option value="CONFIRMED_FRAUD">CONFIRMED_FRAUD</option>
                <option value="DISMISSED">DISMISSED</option>
              </select>
            </div>
            <div>
              <label className="text-xs text-slate-500 block mb-1">Mandatory Resolution Notes</label>
              <textarea
                required
                rows={3}
                value={notes}
                onChange={(e) => setNotes(e.target.value)}
                placeholder="Document investigation findings..."
                className="w-full px-3 py-2 rounded-xl border border-slate-200 dark:border-slate-700 bg-transparent text-xs"
              />
            </div>
            <button
              type="submit"
              disabled={saving}
              className="w-full py-2.5 rounded-xl bg-navy-900 dark:bg-emerald-500 text-white dark:text-navy-950 text-xs font-bold"
            >
              {saving ? 'Saving...' : 'Save Resolution'}
            </button>
          </form>
        </div>
      )}
    </DashboardLayout>
  )
}
