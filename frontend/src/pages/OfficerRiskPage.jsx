import { useEffect, useState } from 'react'
import toast from 'react-hot-toast'
import DashboardLayout from '../components/DashboardLayout'
import api, { extractErrorMessage } from '../lib/api'

export default function OfficerRiskPage() {
  const [apps, setApps] = useState([])
  const [loading, setLoading] = useState(true)

  useEffect(() => {
    api
      .get('/officer/applications?page=0&size=30')
      .then((res) => setApps(res.data?.data?.content || []))
      .catch((err) => toast.error(extractErrorMessage(err)))
      .finally(() => setLoading(false))
  }, [])

  return (
    <DashboardLayout
      title="Credit Risk Assessments"
      subtitle="100-point rule-based demonstration risk scores and debt-to-income breakdowns"
    >
      <div className="bg-white dark:bg-slate-900 rounded-2xl border border-slate-200 dark:border-slate-800 shadow-card overflow-hidden">
        <div className="overflow-x-auto">
          <table className="w-full text-left text-xs sm:text-sm">
            <thead className="bg-slate-50 dark:bg-slate-800/50 text-slate-500 border-b border-slate-200 dark:border-slate-800">
              <tr>
                <th className="py-3 px-4 font-semibold">Application #</th>
                <th className="py-3 px-4 font-semibold">Applicant</th>
                <th className="py-3 px-4 font-semibold">Score</th>
                <th className="py-3 px-4 font-semibold">Risk Category</th>
                <th className="py-3 px-4 font-semibold">DTI %</th>
                <th className="py-3 px-4 font-semibold">Recommendation</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100 dark:divide-slate-800">
              {loading ? (
                <tr>
                  <td colSpan={6} className="py-10 text-center text-slate-400">
                    Loading risk assessments...
                  </td>
                </tr>
              ) : (
                apps.map((app) => (
                  <tr key={app.id}>
                    <td className="py-3 px-4 font-mono text-xs font-bold">{app.applicationNumber}</td>
                    <td className="py-3 px-4">{app.applicantName}</td>
                    <td className="py-3 px-4 font-extrabold">{app.riskAssessment?.totalScore ?? '—'} / 100</td>
                    <td className="py-3 px-4">
                      <span
                        className={`px-2 py-0.5 rounded-full text-[11px] font-semibold ${
                          app.riskAssessment?.riskCategory === 'LOW_RISK'
                            ? 'bg-emerald-500/10 text-emerald-600'
                            : app.riskAssessment?.riskCategory === 'MEDIUM_RISK'
                            ? 'bg-amber-500/10 text-amber-600'
                            : 'bg-rose-500/10 text-rose-600'
                        }`}
                      >
                        {app.riskAssessment?.riskCategory || '—'}
                      </span>
                    </td>
                    <td className="py-3 px-4">
                      {app.riskAssessment ? `${(Number(app.riskAssessment.debtToIncomeRatio) * 100).toFixed(1)}%` : '—'}
                    </td>
                    <td className="py-3 px-4 text-xs text-slate-600 dark:text-slate-300">
                      {app.riskAssessment?.eligibilityRecommendation}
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
