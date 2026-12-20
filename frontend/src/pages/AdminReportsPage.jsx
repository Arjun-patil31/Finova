import { useEffect, useState } from 'react'
import toast from 'react-hot-toast'
import { Download, FileBarChart } from 'lucide-react'
import { Bar, BarChart, CartesianGrid, ResponsiveContainer, Tooltip, XAxis, YAxis } from 'recharts'
import DashboardLayout from '../components/DashboardLayout'
import api, { extractErrorMessage } from '../lib/api'

function formatINR(value) {
  return new Intl.NumberFormat('en-IN', {
    style: 'currency',
    currency: 'INR',
    maximumFractionDigits: 0,
  }).format(Number(value || 0))
}

export default function AdminReportsPage() {
  const [overview, setOverview] = useState(null)
  const [loading, setLoading] = useState(true)
  const [downloading, setDownloading] = useState(false)

  useEffect(() => {
    api.get('/admin/overview')
      .then((res) => setOverview(res.data?.data))
      .catch((err) => toast.error(extractErrorMessage(err)))
      .finally(() => setLoading(false))
  }, [])

  const downloadSummaryPdf = async () => {
    setDownloading(true)
    try {
      const res = await api.get('/reports/admin/summary', { responseType: 'blob' })
      const url = URL.createObjectURL(res.data)
      const a = document.createElement('a')
      a.href = url
      a.download = 'finova-admin-summary.pdf'
      document.body.appendChild(a)
      a.click()
      a.remove()
      URL.revokeObjectURL(url)
      toast.success('Administrative summary PDF downloaded')
    } catch (err) {
      toast.error(extractErrorMessage(err))
    } finally {
      setDownloading(false)
    }
  }

  const chartData = overview
    ? [
        { name: 'Simulated Balances', amount: Number(overview.totalSimulatedBalances || 0) },
        { name: 'Txn Volume', amount: Number(overview.totalTransactionVolume || 0) },
        { name: 'Loans Disbursed', amount: Number(overview.totalLoansDisbursed || 0) },
        { name: 'Outstanding Loans', amount: Number(overview.outstandingLoanAmount || 0) },
      ]
    : []

  return (
    <DashboardLayout
      title="Administrative Reports & Platform Analytics"
      subtitle="Export OpenPDF executive platform summaries and inspect simulated banking volumes"
    >
      <div className="space-y-6">
        <div className="bg-white dark:bg-slate-900 rounded-3xl p-6 border border-slate-200 dark:border-slate-800 shadow-card flex flex-wrap items-center justify-between gap-4">
          <div className="flex items-center gap-3">
            <FileBarChart className="w-8 h-8 text-emerald-500" />
            <div>
              <h2 className="text-base font-bold text-navy-900 dark:text-white">
                Executive Platform Summary Report (OpenPDF)
              </h2>
              <p className="text-xs text-slate-500">
                Includes customer &amp; officer counts, account balances, loan disbursements, overdue EMIs, fraud alerts, and recent transactions.
              </p>
            </div>
          </div>
          <button
            type="button"
            disabled={downloading}
            onClick={downloadSummaryPdf}
            className="inline-flex items-center gap-2 px-5 py-2.5 rounded-xl bg-navy-900 dark:bg-emerald-500 text-white dark:text-navy-950 text-xs font-bold"
          >
            <Download className="w-4 h-4" />
            {downloading ? 'Generating PDF...' : 'Download Summary Report PDF'}
          </button>
        </div>

        <div className="bg-white dark:bg-slate-900 rounded-3xl p-6 border border-slate-200 dark:border-slate-800 shadow-card space-y-4">
          <h3 className="text-base font-bold text-navy-900 dark:text-white">Simulated Financial Exposure Overview</h3>
          {loading ? (
            <div className="h-64 bg-slate-100 dark:bg-slate-800 rounded-2xl animate-pulse" />
          ) : (
            <div className="h-72">
              <ResponsiveContainer width="100%" height="100%">
                <BarChart data={chartData}>
                  <CartesianGrid strokeDasharray="3 3" stroke="#e2e8f0" vertical={false} />
                  <XAxis dataKey="name" tick={{ fontSize: 12 }} />
                  <YAxis tick={{ fontSize: 12 }} />
                  <Tooltip formatter={(v) => formatINR(v)} />
                  <Bar dataKey="amount" fill="#10B981" radius={[8, 8, 0, 0]} />
                </BarChart>
              </ResponsiveContainer>
            </div>
          )}
        </div>
      </div>
    </DashboardLayout>
  )
}
