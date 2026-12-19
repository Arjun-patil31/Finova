import { useEffect, useState } from 'react'
import toast from 'react-hot-toast'
import { Bell, CheckCheck } from 'lucide-react'
import DashboardLayout from '../components/DashboardLayout'
import api, { extractErrorMessage } from '../lib/api'

export default function NotificationsPage() {
  const [items, setItems] = useState([])
  const [loading, setLoading] = useState(true)

  const load = async () => {
    setLoading(true)
    try {
      const res = await api.get('/notifications?page=0&size=30')
      setItems(res.data?.data?.content || [])
    } catch (err) {
      toast.error(extractErrorMessage(err))
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    load()
  }, [])

  const markRead = async (id) => {
    try {
      await api.patch(`/notifications/${id}/read`)
      load()
    } catch (err) {
      toast.error(extractErrorMessage(err))
    }
  }

  const markAllRead = async () => {
    try {
      await api.patch('/notifications/read-all')
      toast.success('All notifications marked as read')
      load()
    } catch (err) {
      toast.error(extractErrorMessage(err))
    }
  }

  return (
    <DashboardLayout title="Notifications" subtitle="System alerts, security events, and account updates">
      <div className="bg-white dark:bg-slate-900 rounded-2xl border border-slate-200 dark:border-slate-800 shadow-card p-6 space-y-4">
        <div className="flex items-center justify-between">
          <h2 className="text-base font-bold text-navy-900 dark:text-white flex items-center gap-2">
            <Bell className="w-4 h-4 text-emerald-500" /> Notification History
          </h2>
          <button
            type="button"
            onClick={markAllRead}
            className="inline-flex items-center gap-1.5 text-xs font-semibold text-emerald-600 hover:underline"
          >
            <CheckCheck className="w-4 h-4" /> Mark all as read
          </button>
        </div>

        {loading ? (
          <div className="space-y-2.5">
            <div className="h-16 rounded-xl bg-slate-100 dark:bg-slate-800 animate-pulse" />
            <div className="h-16 rounded-xl bg-slate-100 dark:bg-slate-800 animate-pulse" />
          </div>
        ) : items.length === 0 ? (
          <div className="text-center py-12 text-sm text-slate-500">You have no notifications yet.</div>
        ) : (
          <div className="space-y-3">
            {items.map((n) => (
              <div
                key={n.id}
                className={`p-4 rounded-2xl border transition flex items-start justify-between gap-4 ${
                  n.read
                    ? 'border-slate-100 dark:border-slate-800 bg-slate-50/40 dark:bg-slate-900'
                    : 'border-emerald-200 dark:border-emerald-800 bg-emerald-50/40 dark:bg-emerald-950/20'
                }`}
              >
                <div>
                  <div className="flex items-center gap-2">
                    <span className="font-bold text-sm text-navy-900 dark:text-white">{n.title}</span>
                    <span className="text-[10px] px-2 py-0.5 rounded-full bg-slate-200/70 dark:bg-slate-800 font-semibold">
                      {n.category}
                    </span>
                  </div>
                  <p className="text-xs text-slate-600 dark:text-slate-400 mt-1">{n.message}</p>
                  <p className="text-[11px] text-slate-400 mt-1.5">{new Date(n.createdAt).toLocaleString()}</p>
                </div>
                {!n.read && (
                  <button
                    type="button"
                    onClick={() => markRead(n.id)}
                    className="text-xs font-semibold text-emerald-600 hover:underline shrink-0"
                  >
                    Mark read
                  </button>
                )}
              </div>
            ))}
          </div>
        )}
      </div>
    </DashboardLayout>
  )
}
