import { Link } from 'react-router-dom'
import { ShieldAlert } from 'lucide-react'

export default function ForbiddenPage() {
  return (
    <div className="min-h-screen flex items-center justify-center bg-slate-50 dark:bg-slate-950 p-6">
      <div className="max-w-md w-full bg-white dark:bg-slate-900 rounded-3xl border border-slate-200 dark:border-slate-800 p-8 text-center shadow-soft space-y-4">
        <div className="w-14 h-14 mx-auto rounded-2xl bg-rose-50 dark:bg-rose-950/40 text-rose-600 flex items-center justify-center">
          <ShieldAlert className="w-7 h-7" />
        </div>
        <h1 className="text-3xl font-extrabold text-navy-900 dark:text-white">403 — Access Denied</h1>
        <p className="text-sm text-slate-600 dark:text-slate-400">
          Your current Finova role does not have permission to view this portal or resource.
        </p>
        <div className="pt-2 flex justify-center gap-3">
          <Link to="/" className="px-5 py-2.5 rounded-xl bg-navy-900 dark:bg-emerald-500 text-white dark:text-navy-950 text-sm font-semibold">
            Return Home
          </Link>
        </div>
      </div>
    </div>
  )
}
