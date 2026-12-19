import { Link } from 'react-router-dom'

export default function NotFoundPage() {
  return (
    <div className="min-h-screen flex items-center justify-center bg-slate-50 dark:bg-slate-950 p-6">
      <div className="max-w-md w-full bg-white dark:bg-slate-900 rounded-3xl border border-slate-200 dark:border-slate-800 p-8 text-center shadow-soft space-y-4">
        <div className="text-5xl font-black text-emerald-500">404</div>
        <h1 className="text-2xl font-extrabold text-navy-900 dark:text-white">Page Not Found</h1>
        <p className="text-sm text-slate-600 dark:text-slate-400">
          The page you requested does not exist or has moved.
        </p>
        <Link
          to="/"
          className="inline-block px-5 py-2.5 rounded-xl bg-navy-900 dark:bg-emerald-500 text-white dark:text-navy-950 text-sm font-semibold"
        >
          Back to Finova
        </Link>
      </div>
    </div>
  )
}
