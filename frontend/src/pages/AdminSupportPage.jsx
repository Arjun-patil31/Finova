import { useCallback, useEffect, useState } from 'react'
import toast from 'react-hot-toast'
import { HelpCircle, MessageSquare, X } from 'lucide-react'
import DashboardLayout from '../components/DashboardLayout'
import api, { extractErrorMessage } from '../lib/api'

export default function AdminSupportPage() {
  const [tickets, setTickets] = useState([])
  const [statusFilter, setStatusFilter] = useState('')
  const [loading, setLoading] = useState(true)
  const [selected, setSelected] = useState(null)
  const [status, setStatus] = useState('RESOLVED')
  const [response, setResponse] = useState('')
  const [saving, setSaving] = useState(false)

  const load = useCallback(async () => {
    setLoading(true)
    try {
      const q = statusFilter ? `status=${statusFilter}&` : ''
      const res = await api.get(`/admin/support/tickets?${q}page=0&size=30`)
      setTickets(res.data?.data?.content || [])
    } catch (err) {
      toast.error(extractErrorMessage(err))
    } finally {
      setLoading(false)
    }
  }, [statusFilter])

  useEffect(() => {
    load()
  }, [load])

  const handleRespond = async (e) => {
    e.preventDefault()
    if (!selected) return
    setSaving(true)
    try {
      await api.patch(`/admin/support/tickets/${selected.id}`, {
        status,
        adminResponse: response,
      })
      toast.success('Ticket updated and customer notified')
      setSelected(null)
      setResponse('')
      load()
    } catch (err) {
      toast.error(extractErrorMessage(err))
    } finally {
      setSaving(false)
    }
  }

  return (
    <DashboardLayout
      title="Customer Support Queue"
      subtitle="Review and resolve customer banking & loan inquiries"
    >
      <div className="bg-white dark:bg-slate-900 rounded-2xl border border-slate-200 dark:border-slate-800 shadow-card overflow-hidden">
        <div className="p-5 border-b border-slate-200 dark:border-slate-800 flex items-center justify-between">
          <h2 className="text-base font-bold text-navy-900 dark:text-white flex items-center gap-2">
            <HelpCircle className="w-4 h-4 text-emerald-500" /> Tickets ({tickets.length})
          </h2>
          <select
            value={statusFilter}
            onChange={(e) => setStatusFilter(e.target.value)}
            className="px-3 py-2 rounded-xl border border-slate-200 dark:border-slate-700 bg-transparent text-xs"
          >
            <option value="">All Statuses</option>
            <option value="OPEN">OPEN</option>
            <option value="IN_PROGRESS">IN_PROGRESS</option>
            <option value="RESOLVED">RESOLVED</option>
            <option value="CLOSED">CLOSED</option>
          </select>
        </div>

        <div className="overflow-x-auto">
          <table className="w-full text-left text-xs sm:text-sm">
            <thead className="bg-slate-50 dark:bg-slate-800/50 text-slate-500 border-b border-slate-200 dark:border-slate-800">
              <tr>
                <th className="py-3 px-4 font-semibold">Ticket #</th>
                <th className="py-3 px-4 font-semibold">Customer</th>
                <th className="py-3 px-4 font-semibold">Category / Priority</th>
                <th className="py-3 px-4 font-semibold">Subject</th>
                <th className="py-3 px-4 font-semibold">Status</th>
                <th className="py-3 px-4 font-semibold text-right">Action</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100 dark:divide-slate-800">
              {loading ? (
                <tr><td colSpan={6} className="py-8 text-center text-slate-400">Loading tickets...</td></tr>
              ) : tickets.length === 0 ? (
                <tr><td colSpan={6} className="py-8 text-center text-slate-500">No tickets found.</td></tr>
              ) : (
                tickets.map((t) => (
                  <tr key={t.id}>
                    <td className="py-3 px-4 font-mono text-xs font-bold">{t.ticketNumber}</td>
                    <td className="py-3 px-4 text-xs">
                      <span className="font-semibold block">{t.customerName}</span>
                      <span className="text-slate-400">{t.customerEmail}</span>
                    </td>
                    <td className="py-3 px-4 text-xs">{t.category} · {t.priority}</td>
                    <td className="py-3 px-4 text-xs font-medium">{t.subject}</td>
                    <td className="py-3 px-4">
                      <span className="px-2 py-0.5 rounded-full bg-slate-100 dark:bg-slate-800 text-[10px] font-semibold">
                        {t.status}
                      </span>
                    </td>
                    <td className="py-3 px-4 text-right">
                      <button
                        type="button"
                        onClick={() => {
                          setSelected(t)
                          setStatus(t.status === 'OPEN' ? 'RESOLVED' : t.status)
                          setResponse(t.adminResponse || '')
                        }}
                        className="inline-flex items-center gap-1 text-xs font-semibold text-emerald-600 hover:underline"
                      >
                        <MessageSquare className="w-3.5 h-3.5" /> Respond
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
            onSubmit={handleRespond}
            className="w-full max-w-md bg-white dark:bg-slate-900 rounded-3xl p-6 border border-slate-200 dark:border-slate-800 space-y-4"
          >
            <div className="flex justify-between items-center">
              <h3 className="text-base font-bold text-navy-900 dark:text-white">{selected.ticketNumber}</h3>
              <button type="button" onClick={() => setSelected(null)}>
                <X className="w-5 h-5 text-slate-400" />
              </button>
            </div>
            <div className="p-3 rounded-xl bg-slate-50 dark:bg-slate-800/50 text-xs space-y-1">
              <p className="font-bold">{selected.subject}</p>
              <p className="text-slate-500">{selected.description}</p>
            </div>
            <div>
              <label className="text-xs text-slate-500 block mb-1">Next Status</label>
              <select
                value={status}
                onChange={(e) => setStatus(e.target.value)}
                className="w-full px-3 py-2 rounded-xl border border-slate-200 dark:border-slate-700 bg-transparent text-xs"
              >
                <option value="IN_PROGRESS">IN_PROGRESS</option>
                <option value="RESOLVED">RESOLVED</option>
                <option value="CLOSED">CLOSED</option>
              </select>
            </div>
            <div>
              <label className="text-xs text-slate-500 block mb-1">Response to Customer</label>
              <textarea
                required
                rows={3}
                value={response}
                onChange={(e) => setResponse(e.target.value)}
                className="w-full px-3 py-2 rounded-xl border border-slate-200 dark:border-slate-700 bg-transparent text-xs"
              />
            </div>
            <button
              type="submit"
              disabled={saving}
              className="w-full py-2.5 rounded-xl bg-navy-900 dark:bg-emerald-500 text-white dark:text-navy-950 text-xs font-bold"
            >
              {saving ? 'Updating...' : 'Send Response'}
            </button>
          </form>
        </div>
      )}
    </DashboardLayout>
  )
}
