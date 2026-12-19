import { Link } from 'react-router-dom'
import { Layers } from 'lucide-react'
import DashboardLayout from '../components/DashboardLayout'
import { getDashboardRouteForUser, useAuth } from '../context/AuthContext'

export default function ModulePlaceholderPage({ title, phase, description }) {
  const { user } = useAuth()
  const home = getDashboardRouteForUser(user)

  return (
    <DashboardLayout title={title} subtitle={`Scheduled module — ${phase}`}>
      <div className="bg-white dark:bg-slate-900 rounded-3xl border border-slate-200 dark:border-slate-800 p-8 sm:p-12 text-center max-w-2xl mx-auto shadow-card space-y-4">
        <div className="w-12 h-12 mx-auto rounded-2xl bg-emerald-500/15 text-emerald-600 flex items-center justify-center">
          <Layers className="w-6 h-6" />
        </div>
        <span className="inline-block px-3 py-1 rounded-full bg-navy-900/10 dark:bg-slate-800 text-xs font-bold text-navy-900 dark:text-emerald-400">
          {phase}
        </span>
        <h2 className="text-2xl font-extrabold text-navy-900 dark:text-white">{title}</h2>
        <p className="text-sm text-slate-600 dark:text-slate-400 leading-relaxed">{description}</p>
        <div className="pt-2">
          <Link
            to={home}
            className="inline-flex items-center px-5 py-2.5 rounded-xl bg-navy-900 dark:bg-emerald-500 text-white dark:text-navy-950 text-sm font-semibold"
          >
            Back to Dashboard
          </Link>
        </div>
      </div>
    </DashboardLayout>
  )
}
