import { useCallback, useEffect, useState } from 'react'
import toast from 'react-hot-toast'
import { CheckCircle2, Eye, XCircle } from 'lucide-react'
import DashboardLayout from '../components/DashboardLayout'
import api, { extractErrorMessage } from '../lib/api'

export default function OfficerKycPage() {
  const [docs, setDocs] = useState([])
  const [statusFilter, setStatusFilter] = useState('PENDING')
  const [loading, setLoading] = useState(true)

  const loadDocs = useCallback(async () => {
    setLoading(true)
    try {
      const q = statusFilter ? `status=${statusFilter}&` : ''
      const res = await api.get(`/officer/kyc?${q}page=0&size=30`)
      setDocs(res.data?.data?.content || [])
    } catch (err) {
      toast.error(extractErrorMessage(err))
    } finally {
      setLoading(false)
    }
  }, [statusFilter])

  useEffect(() => {
    loadDocs()
  }, [loadDocs])

  const previewFile = async (docId) => {
    try {
      const res = await api.get(`/kyc/documents/${docId}/file`, { responseType: 'blob' })
      window.open(URL.createObjectURL(res.data), '_blank', 'noopener,noreferrer')
    } catch (err) {
      toast.error(extractErrorMessage(err))
    }
  }

  const handleVerify = async (docId) => {
    try {
      await api.post(`/officer/kyc/${docId}/verify`)
      toast.success('KYC document verified and customer KYC approved')
      loadDocs()
    } catch (err) {
      toast.error(extractErrorMessage(err))
    }
  }

  const handleReject = async (docId) => {
    const reason = window.prompt('Enter mandatory KYC rejection reason:')
    if (!reason || reason.trim().length < 5) {
      if (reason !== null) toast.error('Rejection reason must be at least 5 characters')
      return
    }
    try {
      await api.post(`/officer/kyc/${docId}/reject`, { reason: reason.trim() })
      toast.success('KYC document rejected')
      loadDocs()
    } catch (err) {
      toast.error(extractErrorMessage(err))
    }
  }

  return (
    <DashboardLayout
      title="KYC Verification Reviews"
      subtitle="Inspect customer sample KYC uploads and approve or reject verification"
    >
      <div className="bg-white dark:bg-slate-900 rounded-2xl border border-slate-200 dark:border-slate-800 shadow-card overflow-hidden">
        <div className="p-5 border-b border-slate-200 dark:border-slate-800 flex items-center justify-between">
          <h2 className="text-base font-bold text-navy-900 dark:text-white">KYC Document Queue</h2>
          <select
            value={statusFilter}
            onChange={(e) => setStatusFilter(e.target.value)}
            className="px-3 py-2 rounded-xl border border-slate-200 dark:border-slate-700 bg-white dark:bg-slate-950 text-xs"
          >
            <option value="">All Documents</option>
            <option value="PENDING">PENDING</option>
            <option value="VERIFIED">VERIFIED</option>
            <option value="REJECTED">REJECTED</option>
          </select>
        </div>

        <div className="overflow-x-auto">
          <table className="w-full text-left text-xs sm:text-sm">
            <thead className="bg-slate-50 dark:bg-slate-800/50 text-slate-500 border-b border-slate-200 dark:border-slate-800">
              <tr>
                <th className="py-3 px-4 font-semibold">Customer</th>
                <th className="py-3 px-4 font-semibold">Category</th>
                <th className="py-3 px-4 font-semibold">Filename</th>
                <th className="py-3 px-4 font-semibold">Status</th>
                <th className="py-3 px-4 font-semibold text-right">Actions</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100 dark:divide-slate-800">
              {loading ? (
                <tr>
                  <td colSpan={5} className="py-10 text-center text-slate-400">
                    Loading KYC submissions...
                  </td>
                </tr>
              ) : docs.length === 0 ? (
                <tr>
                  <td colSpan={5} className="py-10 text-center text-slate-500">
                    No KYC documents matching filter.
                  </td>
                </tr>
              ) : (
                docs.map((d) => (
                  <tr key={d.id}>
                    <td className="py-3 px-4">
                      <span className="font-semibold block">{d.customerName}</span>
                      <span className="text-[11px] text-slate-400">{d.customerEmail}</span>
                    </td>
                    <td className="py-3 px-4 text-xs font-medium">{d.category.replaceAll('_', ' ')}</td>
                    <td className="py-3 px-4 text-xs">{d.originalFilename}</td>
                    <td className="py-3 px-4">
                      <span className="px-2 py-0.5 rounded-full bg-slate-100 dark:bg-slate-800 text-[11px] font-semibold">
                        {d.status}
                      </span>
                    </td>
                    <td className="py-3 px-4 text-right space-x-2">
                      <button
                        type="button"
                        onClick={() => previewFile(d.id)}
                        className="inline-flex items-center gap-1 text-xs font-semibold text-navy-700 dark:text-slate-300 hover:underline"
                      >
                        <Eye className="w-3.5 h-3.5" /> Preview
                      </button>
                      {d.status === 'PENDING' && (
                        <>
                          <button
                            type="button"
                            onClick={() => handleVerify(d.id)}
                            className="inline-flex items-center gap-1 text-xs font-semibold text-emerald-600 hover:underline"
                          >
                            <CheckCircle2 className="w-3.5 h-3.5" /> Verify
                          </button>
                          <button
                            type="button"
                            onClick={() => handleReject(d.id)}
                            className="inline-flex items-center gap-1 text-xs font-semibold text-rose-600 hover:underline"
                          >
                            <XCircle className="w-3.5 h-3.5" /> Reject
                          </button>
                        </>
                      )}
                    </td>
                  </tr>
                ))
              )}
            </tbody>
          </table>
        </div>
      </div>
    </DashboardLayout>
  )
}
