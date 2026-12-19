import { useEffect, useState } from 'react'
import { Link, useSearchParams } from 'react-router-dom'
import { CheckCircle2, XCircle } from 'lucide-react'
import BrandLogo from '../components/BrandLogo'
import api, { extractErrorMessage } from '../lib/api'

export default function VerifyEmailPage() {
  const [params] = useSearchParams()
  const token = params.get('token')
  const [status, setStatus] = useState(token ? 'verifying' : 'error')
  const [message, setMessage] = useState(token ? 'Verifying your email address...' : 'Missing verification token.')

  useEffect(() => {
    if (!token) return
    api
      .post('/auth/verify-email', { token })
      .then(() => {
        setStatus('success')
        setMessage('Your email has been verified successfully.')
      })
      .catch((err) => {
        setStatus('error')
        setMessage(extractErrorMessage(err, 'Invalid or expired verification link.'))
      })
  }, [token])

  return (
    <div className="min-h-screen flex items-center justify-center bg-slate-50 dark:bg-slate-950 p-6">
      <div className="w-full max-w-md bg-white dark:bg-slate-900 rounded-3xl border border-slate-200 dark:border-slate-800 p-8 shadow-soft text-center space-y-5">
        <div className="flex justify-center">
          <BrandLogo darkText />
        </div>
        {status === 'verifying' && (
          <div className="h-10 w-10 mx-auto rounded-full border-4 border-emerald-500 border-t-transparent animate-spin" />
        )}
        {status === 'success' && <CheckCircle2 className="w-12 h-12 text-emerald-500 mx-auto" />}
        {status === 'error' && <XCircle className="w-12 h-12 text-rose-500 mx-auto" />}
        <h1 className="text-xl font-bold text-navy-900 dark:text-white">Email Verification</h1>
        <p className="text-sm text-slate-600 dark:text-slate-400">{message}</p>
        <Link
          to="/login"
          className="inline-block w-full py-3 rounded-xl bg-navy-900 dark:bg-emerald-500 text-white dark:text-navy-950 font-semibold text-sm"
        >
          Go to Sign In
        </Link>
      </div>
    </div>
  )
}
