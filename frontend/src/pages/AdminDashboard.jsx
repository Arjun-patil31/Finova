import { useCallback, useEffect, useState } from 'react'
import toast from 'react-hot-toast'
import { ArrowLeftRight, Briefcase, Lock, Plus, ShieldCheck, UserCheck, Users, Wallet, X } from 'lucide-react'
import DashboardLayout from '../components/DashboardLayout'
import api, { extractErrorMessage } from '../lib/api'

export default function AdminDashboard() {
  const [overview, setOverview] = useState(null)
  const [users, setUsers] = useState([])
  const [auditLogs, setAuditLogs] = useState([])
  const [roleFilter, setRoleFilter] = useState('')
  const [search, setSearch] = useState('')
  const [loading, setLoading] = useState(true)
  const [modalOpen, setModalOpen] = useState(false)
  const [staffForm, setStaffForm] = useState({
    firstName: '',
    lastName: '',
    email: '',
    phone: '',
    password: '',
    role: 'LOAN_OFFICER',
  })

  const loadData = useCallback(async () => {
    setLoading(true)
    try {
      const params = new URLSearchParams({ page: '0', size: '20' })
      if (roleFilter) params.set('role', roleFilter)
      if (search.trim()) params.set('search', search.trim())

      const [overviewRes, usersRes, auditRes] = await Promise.all([
        api.get('/admin/overview'),
        api.get(`/admin/users?${params.toString()}`),
        api.get('/admin/audit-logs?page=0&size=10'),
      ])
      setOverview(overviewRes.data?.data)
      setUsers(usersRes.data?.data?.content || [])
      setAuditLogs(auditRes.data?.data?.content || [])
    } catch (err) {
      toast.error(extractErrorMessage(err, 'Failed to load admin dashboard'))
    } finally {
      setLoading(false)
    }
  }, [roleFilter, search])

  useEffect(() => {
    loadData()
  }, [loadData])

  const handleToggleUserStatus = async (userId, nextActive) => {
    try {
      await api.patch(`/admin/users/${userId}/status?active=${nextActive}`)
      toast.success(`User ${nextActive ? 'activated' : 'deactivated'}`)
      loadData()
    } catch (err) {
      toast.error(extractErrorMessage(err))
    }
  }

  const handleCreateStaff = async (e) => {
    e.preventDefault()
    try {
      await api.post('/admin/staff', staffForm)
      toast.success(`${staffForm.role} account created successfully`)
      setModalOpen(false)
      setStaffForm({ firstName: '', lastName: '', email: '', phone: '', password: '', role: 'LOAN_OFFICER' })
      loadData()
    } catch (err) {
      toast.error(extractErrorMessage(err))
    }
  }

  return (
    <DashboardLayout
      title="Administrator Command Center"
      subtitle="Manage users, loan officers, roles, and security audit trails"
    >
      <div className="space-y-6">
        {/* KPI Row */}
        <div className="grid sm:grid-cols-2 lg:grid-cols-4 gap-4">
          {[
            { label: 'Customers', val: overview?.totalCustomers ?? 0, icon: UserCheck },
            { label: 'Loan Officers', val: overview?.totalLoanOfficers ?? 0, icon: Briefcase },
            { label: 'Bank Accounts', val: `${overview?.activeBankAccounts ?? 0} / ${overview?.totalBankAccounts ?? 0} active`, icon: Wallet },
            { label: 'Frozen Accounts', val: overview?.frozenBankAccounts ?? 0, icon: Lock },
            {
              label: 'Simulated Balances',
              val: new Intl.NumberFormat('en-IN', { style: 'currency', currency: 'INR', maximumFractionDigits: 0 }).format(
                Number(overview?.totalSimulatedBalances || 0)
              ),
              icon: Wallet,
            },
            {
              label: 'Loans Disbursed',
              val: new Intl.NumberFormat('en-IN', { style: 'currency', currency: 'INR', maximumFractionDigits: 0 }).format(
                Number(overview?.totalLoansDisbursed || 0)
              ),
              icon: Briefcase,
            },
            {
              label: 'Outstanding Loans',
              val: new Intl.NumberFormat('en-IN', { style: 'currency', currency: 'INR', maximumFractionDigits: 0 }).format(
                Number(overview?.outstandingLoanAmount || 0)
              ),
              icon: ShieldCheck,
            },
            { label: 'Pending / Overdue', val: `${overview?.pendingApplications ?? 0} apps · ${overview?.overdueEmis ?? 0} EMIs`, icon: ArrowLeftRight },
            { label: 'Fraud / Support', val: `${overview?.openFraudAlerts ?? 0} alerts · ${overview?.openSupportTickets ?? 0} tickets`, icon: Lock },
          ].map((k) => {
            const Icon = k.icon
            return (
              <div
                key={k.label}
                className="bg-white dark:bg-slate-900 rounded-2xl p-5 border border-slate-200 dark:border-slate-800 shadow-card"
              >
                <div className="flex items-center justify-between text-xs text-slate-500">
                  <span>{k.label}</span>
                  <Icon className="w-4 h-4 text-emerald-500" />
                </div>
                <p className="mt-2 text-2xl font-extrabold text-navy-900 dark:text-white">
                  {loading ? '—' : k.val}
                </p>
              </div>
            )
          })}
        </div>

        {/* User Management Table */}
        <div className="bg-white dark:bg-slate-900 rounded-2xl border border-slate-200 dark:border-slate-800 shadow-card overflow-hidden">
          <div className="p-5 border-b border-slate-200 dark:border-slate-800 flex flex-wrap items-center justify-between gap-3">
            <div>
              <h2 className="text-base font-bold text-navy-900 dark:text-white">Users &amp; Staff Directory</h2>
              <p className="text-xs text-slate-500">Live PostgreSQL records</p>
            </div>
            <div className="flex flex-wrap items-center gap-2.5">
              <input
                type="text"
                value={search}
                onChange={(e) => setSearch(e.target.value)}
                placeholder="Search name or email..."
                className="px-3 py-2 rounded-xl border border-slate-200 dark:border-slate-700 bg-slate-50 dark:bg-slate-950 text-xs outline-none"
              />
              <select
                value={roleFilter}
                onChange={(e) => setRoleFilter(e.target.value)}
                className="px-3 py-2 rounded-xl border border-slate-200 dark:border-slate-700 bg-slate-50 dark:bg-slate-950 text-xs outline-none"
              >
                <option value="">All Roles</option>
                <option value="CUSTOMER">Customer</option>
                <option value="LOAN_OFFICER">Loan Officer</option>
                <option value="ADMIN">Admin</option>
              </select>
              <button
                type="button"
                onClick={() => setModalOpen(true)}
                className="inline-flex items-center gap-1.5 px-3.5 py-2 rounded-xl bg-navy-900 dark:bg-emerald-500 text-white dark:text-navy-950 text-xs font-semibold"
              >
                <Plus className="w-4 h-4" /> Create Staff
              </button>
            </div>
          </div>

          <div className="overflow-x-auto">
            <table className="w-full text-left text-xs sm:text-sm">
              <thead className="bg-slate-50 dark:bg-slate-800/50 text-slate-500 border-b border-slate-200 dark:border-slate-800">
                <tr>
                  <th className="py-3 px-4 font-semibold">Name</th>
                  <th className="py-3 px-4 font-semibold">Email</th>
                  <th className="py-3 px-4 font-semibold">Roles</th>
                  <th className="py-3 px-4 font-semibold">KYC</th>
                  <th className="py-3 px-4 font-semibold">Status</th>
                  <th className="py-3 px-4 font-semibold text-right">Action</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100 dark:divide-slate-800">
                {users.map((u) => (
                  <tr key={u.id}>
                    <td className="py-3 px-4 font-semibold text-navy-900 dark:text-white">{u.fullName}</td>
                    <td className="py-3 px-4 text-slate-600 dark:text-slate-300">{u.email}</td>
                    <td className="py-3 px-4">
                      <span className="px-2 py-0.5 rounded-full bg-navy-900/10 dark:bg-slate-800 text-navy-900 dark:text-slate-200 text-xs font-semibold">
                        {u.roles?.join(', ')}
                      </span>
                    </td>
                    <td className="py-3 px-4 text-xs">{u.kycStatus}</td>
                    <td className="py-3 px-4">
                      <span
                        className={`px-2 py-0.5 rounded-full text-xs font-semibold ${
                          u.active
                            ? 'bg-emerald-500/10 text-emerald-600'
                            : 'bg-rose-500/10 text-rose-600'
                        }`}
                      >
                        {u.active ? 'Active' : 'Inactive'}
                      </span>
                    </td>
                    <td className="py-3 px-4 text-right">
                      <button
                        type="button"
                        onClick={() => handleToggleUserStatus(u.id, !u.active)}
                        className="text-xs font-semibold text-navy-700 dark:text-emerald-400 hover:underline"
                      >
                        {u.active ? 'Deactivate' : 'Activate'}
                      </button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>

        {/* Recent Audit Logs */}
        <div className="bg-white dark:bg-slate-900 rounded-2xl border border-slate-200 dark:border-slate-800 shadow-card p-5">
          <h2 className="text-base font-bold text-navy-900 dark:text-white mb-3">Recent Security &amp; Admin Audit Logs</h2>
          <div className="space-y-2">
            {auditLogs.map((log) => (
              <div
                key={log.id}
                className="flex flex-wrap items-center justify-between gap-2 p-3 rounded-xl bg-slate-50 dark:bg-slate-800/40 text-xs"
              >
                <div>
                  <span className="font-bold text-navy-900 dark:text-white">{log.action}</span>
                  <span className="text-slate-500 ml-2">{log.description}</span>
                </div>
                <div className="flex items-center gap-2">
                  <span
                    className={`px-2 py-0.5 rounded-full font-semibold ${
                      log.outcome === 'SUCCESS'
                        ? 'bg-emerald-500/10 text-emerald-600'
                        : 'bg-rose-500/10 text-rose-600'
                    }`}
                  >
                    {log.outcome}
                  </span>
                  <span className="text-slate-400">{new Date(log.createdAt).toLocaleString()}</span>
                </div>
              </div>
            ))}
          </div>
        </div>
      </div>

      {/* Create Staff Modal */}
      {modalOpen && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-950/60 p-4">
          <div className="w-full max-w-md bg-white dark:bg-slate-900 rounded-3xl p-6 border border-slate-200 dark:border-slate-800 space-y-4">
            <div className="flex items-center justify-between">
              <h3 className="text-lg font-bold text-navy-900 dark:text-white">Create Staff Account</h3>
              <button type="button" onClick={() => setModalOpen(false)}>
                <X className="w-5 h-5 text-slate-400" />
              </button>
            </div>
            <form onSubmit={handleCreateStaff} className="space-y-3">
              <div className="grid grid-cols-2 gap-3">
                <input
                  required
                  placeholder="First Name"
                  value={staffForm.firstName}
                  onChange={(e) => setStaffForm({ ...staffForm, firstName: e.target.value })}
                  className="px-3 py-2 rounded-xl border border-slate-200 dark:border-slate-700 bg-transparent text-sm"
                />
                <input
                  required
                  placeholder="Last Name"
                  value={staffForm.lastName}
                  onChange={(e) => setStaffForm({ ...staffForm, lastName: e.target.value })}
                  className="px-3 py-2 rounded-xl border border-slate-200 dark:border-slate-700 bg-transparent text-sm"
                />
              </div>
              <input
                type="email"
                required
                placeholder="Email (e.g. officer3@finova.local)"
                value={staffForm.email}
                onChange={(e) => setStaffForm({ ...staffForm, email: e.target.value })}
                className="w-full px-3 py-2 rounded-xl border border-slate-200 dark:border-slate-700 bg-transparent text-sm"
              />
              <input
                required
                placeholder="Phone (+919876543210)"
                value={staffForm.phone}
                onChange={(e) => setStaffForm({ ...staffForm, phone: e.target.value })}
                className="w-full px-3 py-2 rounded-xl border border-slate-200 dark:border-slate-700 bg-transparent text-sm"
              />
              <select
                value={staffForm.role}
                onChange={(e) => setStaffForm({ ...staffForm, role: e.target.value })}
                className="w-full px-3 py-2 rounded-xl border border-slate-200 dark:border-slate-700 bg-white dark:bg-slate-900 text-sm"
              >
                <option value="LOAN_OFFICER">LOAN_OFFICER</option>
                <option value="ADMIN">ADMIN</option>
              </select>
              <input
                type="password"
                required
                placeholder="Strong Password"
                value={staffForm.password}
                onChange={(e) => setStaffForm({ ...staffForm, password: e.target.value })}
                className="w-full px-3 py-2 rounded-xl border border-slate-200 dark:border-slate-700 bg-transparent text-sm"
              />
              <button
                type="submit"
                className="w-full py-2.5 rounded-xl bg-navy-900 dark:bg-emerald-500 text-white dark:text-navy-950 font-semibold text-sm"
              >
                Create Staff User
              </button>
            </form>
          </div>
        </div>
      )}
    </DashboardLayout>
  )
}
