import { useCallback, useEffect, useState } from 'react'
import toast from 'react-hot-toast'
import { AlertTriangle, BadgeCheck, Eye, FileUp, ShieldAlert, UploadCloud } from 'lucide-react'
import DashboardLayout from '../components/DashboardLayout'
import { useAuth } from '../context/AuthContext'
import api, { extractErrorMessage } from '../lib/api'

const CATEGORIES = [
  { value: 'IDENTITY_PROOF', label: 'Identity Proof (Sample)' },
  { value: 'ADDRESS_PROOF', label: 'Address Proof (Sample)' },
  { value: 'INCOME_PROOF', label: 'Income Proof (Sample)' },
  { value: 'EMPLOYMENT_PROOF', label: 'Employment Proof (Sample)' },
  { value: 'BANK_STATEMENT', label: 'Bank Statement (Sample)' },
]

export default function KycVerificationPage() {
  const { user, syncProfile } = useAuth()
  const [documents, setDocuments] = useState([])
  const [loading, setLoading] = useState(true)
  const [category, setCategory] = useState('IDENTITY_PROOF')
  const [docNumberMasked, setDocNumberMasked] = useState('')
  const [file, setFile] = useState(null)
  const [uploading, setUploading] = useState(false)

  const loadDocuments = useCallback(async () => {
    setLoading(true)
    try {
      const res = await api.get('/kyc/documents/me')
      setDocuments(res.data?.data || [])
      await syncProfile()
    } catch (err) {
      toast.error(extractErrorMessage(err))
    } finally {
      setLoading(false)
    }
  }, [syncProfile])

  useEffect(() => {
    loadDocuments()
  }, [loadDocuments])

  const handleUpload = async (e) => {
    e.preventDefault()
    if (!file) {
      toast.error('Please choose a PDF, JPG, or PNG file')
      return
    }
    setUploading(true)
    try {
      const formData = new FormData()
      formData.append('category', category)
      if (docNumberMasked.trim()) {
        formData.append('documentNumberMasked', docNumberMasked.trim())
      }
      formData.append('file', file)

      await api.post('/kyc/documents', formData, {
        headers: { 'Content-Type': 'multipart/form-data' },
      })
      toast.success('Sample KYC document uploaded for officer verification')
      setFile(null)
      setDocNumberMasked('')
      loadDocuments()
    } catch (err) {
      toast.error(extractErrorMessage(err))
    } finally {
      setUploading(false)
    }
  }

  const handlePreview = async (doc) => {
    try {
      const res = await api.get(`/kyc/documents/${doc.id}/file`, { responseType: 'blob' })
      const blobUrl = URL.createObjectURL(res.data)
      window.open(blobUrl, '_blank', 'noopener,noreferrer')
    } catch (err) {
      toast.error(extractErrorMessage(err, 'Could not load document preview'))
    }
  }

  return (
    <DashboardLayout
      title="KYC Verification"
      subtitle="Upload fictional sample documents for Loan Officer verification"
    >
      <div className="space-y-6">
        {/* Mandatory Demo Warning */}
        <div className="rounded-2xl bg-amber-50 dark:bg-amber-950/40 border border-amber-200 dark:border-amber-800 p-4 flex items-start gap-3 text-sm text-amber-900 dark:text-amber-200">
          <AlertTriangle className="w-5 h-5 text-amber-600 shrink-0 mt-0.5" />
          <div>
            <p className="font-bold">Demonstration Notice — Do Not Upload Real Documents</p>
            <p className="text-xs mt-0.5">
              Finova is a simulated portfolio platform. Please upload only sample or fictional PDF, JPG, or PNG files
              (max 5 MB). Never upload real national IDs, tax cards, or actual financial statements.
            </p>
          </div>
        </div>

        <div className="grid lg:grid-cols-12 gap-6">
          {/* Upload Form */}
          <form
            onSubmit={handleUpload}
            className="lg:col-span-5 bg-white dark:bg-slate-900 rounded-3xl p-6 border border-slate-200 dark:border-slate-800 shadow-card space-y-4 h-fit"
          >
            <div className="flex items-center justify-between">
              <h2 className="text-base font-bold text-navy-900 dark:text-white flex items-center gap-2">
                <FileUp className="w-4 h-4 text-emerald-500" /> Submit Document
              </h2>
              <span
                className={`px-2.5 py-0.5 rounded-full text-xs font-semibold ${
                  user?.kycStatus === 'VERIFIED'
                    ? 'bg-emerald-500/10 text-emerald-600'
                    : user?.kycStatus === 'REJECTED'
                    ? 'bg-rose-500/10 text-rose-600'
                    : 'bg-amber-500/10 text-amber-600'
                }`}
              >
                Status: {user?.kycStatus}
              </span>
            </div>

            <div>
              <label className="block text-xs font-medium text-slate-500 mb-1.5">Document Category</label>
              <select
                value={category}
                onChange={(e) => setCategory(e.target.value)}
                className="w-full px-3.5 py-2.5 rounded-xl border border-slate-200 dark:border-slate-700 bg-white dark:bg-slate-950 text-sm"
              >
                {CATEGORIES.map((c) => (
                  <option key={c.value} value={c.value}>
                    {c.label}
                  </option>
                ))}
              </select>
            </div>

            <div>
              <label className="block text-xs font-medium text-slate-500 mb-1.5">
                Sample Reference / Masked ID (Optional)
              </label>
              <input
                value={docNumberMasked}
                onChange={(e) => setDocNumberMasked(e.target.value)}
                placeholder="e.g. DEMO-ID-XXXX1234"
                maxLength={60}
                className="w-full px-3.5 py-2.5 rounded-xl border border-slate-200 dark:border-slate-700 bg-transparent text-sm"
              />
            </div>

            <div>
              <label className="block text-xs font-medium text-slate-500 mb-1.5">
                Document File (PDF, JPG, PNG · Max 5 MB)
              </label>
              <label className="flex flex-col items-center justify-center p-6 rounded-2xl border-2 border-dashed border-slate-200 dark:border-slate-700 hover:border-emerald-400 cursor-pointer text-center transition">
                <UploadCloud className="w-7 h-7 text-emerald-500 mb-2" />
                <span className="text-xs font-semibold text-navy-900 dark:text-white">
                  {file ? file.name : 'Click to select sample PDF, JPG, or PNG'}
                </span>
                {file && (
                  <span className="text-[11px] text-slate-400 mt-1">
                    {(file.size / 1024).toFixed(1)} KB
                  </span>
                )}
                <input
                  type="file"
                  accept=".pdf,.jpg,.jpeg,.png,application/pdf,image/jpeg,image/png"
                  onChange={(e) => setFile(e.target.files?.[0] || null)}
                  className="hidden"
                />
              </label>
            </div>

            <button
              type="submit"
              disabled={uploading}
              className="w-full py-3 rounded-xl bg-navy-900 hover:bg-navy-800 dark:bg-emerald-500 dark:hover:bg-emerald-600 text-white dark:text-navy-950 font-semibold text-sm transition disabled:opacity-50"
            >
              {uploading ? 'Uploading Securely...' : 'Submit for KYC Review'}
            </button>
          </form>

          {/* Submitted Documents List */}
          <div className="lg:col-span-7 bg-white dark:bg-slate-900 rounded-3xl p-6 border border-slate-200 dark:border-slate-800 shadow-card">
            <h2 className="text-base font-bold text-navy-900 dark:text-white mb-4 flex items-center gap-2">
              <BadgeCheck className="w-4 h-4 text-emerald-500" /> Submitted KYC Documents
            </h2>

            {loading ? (
              <div className="space-y-3">
                <div className="h-16 rounded-2xl bg-slate-100 dark:bg-slate-800 animate-pulse" />
                <div className="h-16 rounded-2xl bg-slate-100 dark:bg-slate-800 animate-pulse" />
              </div>
            ) : documents.length === 0 ? (
              <div className="text-center py-12 text-sm text-slate-500">
                No KYC documents uploaded yet. Upload a sample document to initiate verification.
              </div>
            ) : (
              <div className="space-y-3">
                {documents.map((doc) => (
                  <div
                    key={doc.id}
                    className="p-4 rounded-2xl border border-slate-100 dark:border-slate-800 bg-slate-50/60 dark:bg-slate-800/40 flex flex-wrap items-center justify-between gap-3"
                  >
                    <div className="space-y-1">
                      <div className="flex items-center gap-2">
                        <span className="font-bold text-sm text-navy-900 dark:text-white">
                          {doc.category.replaceAll('_', ' ')}
                        </span>
                        <span
                          className={`px-2 py-0.5 rounded-full text-[10px] font-semibold ${
                            doc.status === 'VERIFIED'
                              ? 'bg-emerald-500/10 text-emerald-600'
                              : doc.status === 'REJECTED'
                              ? 'bg-rose-500/10 text-rose-600'
                              : 'bg-amber-500/10 text-amber-600'
                          }`}
                        >
                          {doc.status}
                        </span>
                      </div>
                      <p className="text-xs text-slate-500">
                        {doc.originalFilename} · {(doc.fileSizeBytes / 1024).toFixed(1)} KB · Submitted{' '}
                        {new Date(doc.submittedAt).toLocaleString()}
                      </p>
                      {doc.rejectionReason && (
                        <p className="text-xs text-rose-600 flex items-center gap-1 mt-1">
                          <ShieldAlert className="w-3.5 h-3.5 shrink-0" /> Rejection reason: {doc.rejectionReason}
                        </p>
                      )}
                    </div>
                    <button
                      type="button"
                      onClick={() => handlePreview(doc)}
                      className="inline-flex items-center gap-1.5 px-3 py-2 rounded-xl border border-slate-200 dark:border-slate-700 text-xs font-semibold hover:bg-white dark:hover:bg-slate-800"
                    >
                      <Eye className="w-3.5 h-3.5" /> Preview
                    </button>
                  </div>
                ))}
              </div>
            )}
          </div>
        </div>
      </div>
    </DashboardLayout>
  )
}
