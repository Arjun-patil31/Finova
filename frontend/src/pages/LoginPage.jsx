import { useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import toast from 'react-hot-toast'
import { ArrowRight, Eye, EyeOff, Lock, Mail, ShieldCheck } from 'lucide-react'
import BrandLogo from '../components/BrandLogo'
import { getDashboardRouteForUser, useAuth } from '../context/AuthContext'
import { extractErrorMessage } from '../lib/api'

const DEMO_ACCOUNTS = [
  { label: 'Customer (Aarav)', email: 'aarav.sharma@finova.local', pass: 'FinovaUser@2026!', role: 'CUSTOMER' },
  { label: 'Loan Officer (Ananya)', email: 'officer1@finova.local', pass: 'FinovaOfficer@2026!', role: 'LOAN_OFFICER' },
  { label: 'Admin (Vikram)', email: 'admin@finova.local', pass: 'FinovaAdmin@2026!', role: 'ADMIN' },
]

export default function LoginPage() {
  const { login } = useAuth()
  const navigate = useNavigate()
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [showPassword, setShowPassword] = useState(false)
  const [submitting, setSubmitting] = useState(false)

  const handleSubmit = async (e) => {
    e.preventDefault()
    setSubmitting(true)
    try {
      const user = await login(email, password)
      toast.success(`Welcome back, ${user.firstName}!`)
      navigate(getDashboardRouteForUser(user), { replace: true })
    } catch (err) {
      toast.error(extractErrorMessage(err, 'Unable to sign in'))
    } finally {
      setSubmitting(false)
    }
  }

  return (
    <div className="min-h-screen grid lg:grid-cols-2 bg-slate-50 dark:bg-slate-950">
      {/* Left Brand Panel */}
      <div className="hidden lg:flex flex-col justify-between hero-fluted text-white p-12">
        <Link to="/">
          <BrandLogo />
        </Link>
        <div className="max-w-md space-y-5">
          <span className="inline-flex items-center gap-2 px-3 py-1 rounded-full bg-emerald-400/15 border border-emerald-400/30 text-xs font-semibold text-emerald-300">
            <ShieldCheck className="w-4 h-4" /> Role-Based JWT Security
          </span>
          <h1 className="text-4xl font-extrabold leading-tight">
            Sign in to your simulated Finova workspace.
          </h1>
          <p className="text-slate-300 text-sm leading-relaxed">
            Access Customer Banking, Loan Officer Underwriting, or System Administration with Spring Security
            authentication and automatic refresh-token rotation.
          </p>
        </div>
        <p className="text-xs text-slate-400">
          Demonstration environment only — do not enter real financial credentials.
        </p>
      </div>

      {/* Right Form Panel */}
      <div className="flex items-center justify-center p-6 sm:p-10">
        <div className="w-full max-w-md space-y-6">
          <div className="lg:hidden">
            <Link to="/">
              <BrandLogo darkText />
            </Link>
          </div>

          <div>
            <h2 className="text-2xl sm:text-3xl font-extrabold text-navy-900 dark:text-white">Welcome back</h2>
            <p className="mt-1.5 text-sm text-slate-500 dark:text-slate-400">
              Don&apos;t have an account?{' '}
              <Link to="/register" className="font-semibold text-emerald-600 hover:text-emerald-500">
                Create customer account
              </Link>
            </p>
          </div>

          <form onSubmit={handleSubmit} className="space-y-4">
            <div>
              <label className="block text-sm font-medium text-slate-700 dark:text-slate-300 mb-1.5">
                Email address
              </label>
              <div className="relative">
                <Mail className="w-4 h-4 text-slate-400 absolute left-3.5 top-3.5" />
                <input
                  type="email"
                  required
                  value={email}
                  onChange={(e) => setEmail(e.target.value)}
                  placeholder="you@finova.local"
                  className="w-full pl-10 pr-4 py-2.5 rounded-xl border border-slate-200 dark:border-slate-700 bg-white dark:bg-slate-900 text-sm outline-none focus:ring-2 focus:ring-emerald-500"
                />
              </div>
            </div>

            <div>
              <div className="flex items-center justify-between mb-1.5">
                <label className="block text-sm font-medium text-slate-700 dark:text-slate-300">Password</label>
                <Link to="/forgot-password" className="text-xs font-semibold text-emerald-600 hover:text-emerald-500">
                  Forgot password?
                </Link>
              </div>
              <div className="relative">
                <Lock className="w-4 h-4 text-slate-400 absolute left-3.5 top-3.5" />
                <input
                  type={showPassword ? 'text' : 'password'}
                  required
                  value={password}
                  onChange={(e) => setPassword(e.target.value)}
                  placeholder="••••••••"
                  className="w-full pl-10 pr-10 py-2.5 rounded-xl border border-slate-200 dark:border-slate-700 bg-white dark:bg-slate-900 text-sm outline-none focus:ring-2 focus:ring-emerald-500"
                />
                <button
                  type="button"
                  onClick={() => setShowPassword((s) => !s)}
                  className="absolute right-3 top-3 text-slate-400 hover:text-slate-600"
                >
                  {showPassword ? <EyeOff className="w-4 h-4" /> : <Eye className="w-4 h-4" />}
                </button>
              </div>
            </div>

            <button
              type="submit"
              disabled={submitting}
              className="w-full py-3 rounded-xl bg-navy-900 hover:bg-navy-800 dark:bg-emerald-500 dark:hover:bg-emerald-600 text-white dark:text-navy-950 font-semibold text-sm inline-flex items-center justify-center gap-2 transition disabled:opacity-60"
            >
              {submitting ? 'Signing in...' : 'Sign In'}
              <ArrowRight className="w-4 h-4" />
            </button>
          </form>

          {/* Local Demo Accounts Quick-Fill */}
          {import.meta.env.DEV && (
            <div className="rounded-2xl border border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-900 p-4 space-y-2.5">
              <p className="text-xs font-bold uppercase tracking-wider text-slate-500">
                Local Dev Demo Credentials
              </p>
              <div className="grid gap-2">
                {DEMO_ACCOUNTS.map((acc) => (
                  <button
                    key={acc.email}
                    type="button"
                    onClick={() => {
                      setEmail(acc.email)
                      setPassword(acc.pass)
                    }}
                    className="flex items-center justify-between px-3 py-2 rounded-xl border border-slate-100 dark:border-slate-800 hover:border-emerald-400 hover:bg-emerald-50/40 dark:hover:bg-emerald-950/20 text-left text-xs transition"
                  >
                    <div>
                      <span className="font-semibold text-navy-900 dark:text-white">{acc.label}</span>
                      <span className="block text-slate-500">{acc.email}</span>
                    </div>
                    <span className="px-2 py-0.5 rounded-full bg-slate-100 dark:bg-slate-800 text-[10px] font-semibold text-slate-600 dark:text-slate-300">
                      Fill
                    </span>
                  </button>
                ))}
              </div>
            </div>
          )}
        </div>
      </div>
    </div>
  )
}
