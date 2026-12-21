import { useState } from 'react'
import toast from 'react-hot-toast'
import DashboardLayout from '../components/DashboardLayout'
import ColorThemePicker from '../components/ColorThemePicker'
import { useAuth } from '../context/AuthContext'
import api, { extractErrorMessage } from '../lib/api'

export default function SettingsPage() {
  const { user, updateUserLocal, logout } = useAuth()
  const [profile, setProfile] = useState({
    firstName: user?.firstName || '',
    lastName: user?.lastName || '',
    phone: user?.phone || '',
    addressLine: user?.addressLine || '',
    city: user?.city || '',
    state: user?.state || '',
    postalCode: user?.postalCode || '',
    country: user?.country || 'India',
    darkMode: Boolean(user?.darkMode),
    emailNotifications: user?.emailNotifications ?? true,
  })
  const [passwords, setPasswords] = useState({ currentPassword: '', newPassword: '' })
  const [savingProfile, setSavingProfile] = useState(false)
  const [savingPassword, setSavingPassword] = useState(false)

  const handleSaveProfile = async (e) => {
    e.preventDefault()
    setSavingProfile(true)
    try {
      const res = await api.put('/users/me', profile)
      updateUserLocal(res.data?.data)
      toast.success('Profile updated successfully')
    } catch (err) {
      toast.error(extractErrorMessage(err))
    } finally {
      setSavingProfile(false)
    }
  }

  const handleChangePassword = async (e) => {
    e.preventDefault()
    setSavingPassword(true)
    try {
      await api.post('/auth/change-password', passwords)
      toast.success('Password updated. Please sign in again.')
      await logout()
    } catch (err) {
      toast.error(extractErrorMessage(err))
    } finally {
      setSavingPassword(false)
    }
  }

  return (
    <DashboardLayout title="Profile & Security Settings" subtitle="Manage your personal information and credentials">
      <div className="grid lg:grid-cols-12 gap-6">
        <form
          onSubmit={handleSaveProfile}
          className="lg:col-span-7 bg-white dark:bg-slate-900 rounded-2xl p-6 border border-slate-200 dark:border-slate-800 shadow-card space-y-4"
        >
          <h2 className="text-base font-bold text-navy-900 dark:text-white">Personal Information</h2>
          <div className="grid sm:grid-cols-2 gap-4">
            <div>
              <label className="text-xs font-medium text-slate-500">First Name</label>
              <input
                required
                value={profile.firstName}
                onChange={(e) => setProfile({ ...profile, firstName: e.target.value })}
                className="mt-1 w-full px-3.5 py-2.5 rounded-xl border border-slate-200 dark:border-slate-700 bg-transparent text-sm"
              />
            </div>
            <div>
              <label className="text-xs font-medium text-slate-500">Last Name</label>
              <input
                required
                value={profile.lastName}
                onChange={(e) => setProfile({ ...profile, lastName: e.target.value })}
                className="mt-1 w-full px-3.5 py-2.5 rounded-xl border border-slate-200 dark:border-slate-700 bg-transparent text-sm"
              />
            </div>
          </div>

          <div className="grid sm:grid-cols-2 gap-4">
            <div>
              <label className="text-xs font-medium text-slate-500">Phone</label>
              <input
                required
                value={profile.phone}
                onChange={(e) => setProfile({ ...profile, phone: e.target.value })}
                className="mt-1 w-full px-3.5 py-2.5 rounded-xl border border-slate-200 dark:border-slate-700 bg-transparent text-sm"
              />
            </div>
            <div>
              <label className="text-xs font-medium text-slate-500">Country</label>
              <input
                value={profile.country}
                onChange={(e) => setProfile({ ...profile, country: e.target.value })}
                className="mt-1 w-full px-3.5 py-2.5 rounded-xl border border-slate-200 dark:border-slate-700 bg-transparent text-sm"
              />
            </div>
          </div>

          <div>
            <label className="text-xs font-medium text-slate-500">Address</label>
            <input
              value={profile.addressLine}
              onChange={(e) => setProfile({ ...profile, addressLine: e.target.value })}
              placeholder="Street address"
              className="mt-1 w-full px-3.5 py-2.5 rounded-xl border border-slate-200 dark:border-slate-700 bg-transparent text-sm"
            />
          </div>

          <div className="grid sm:grid-cols-3 gap-4">
            <input
              placeholder="City"
              value={profile.city}
              onChange={(e) => setProfile({ ...profile, city: e.target.value })}
              className="px-3.5 py-2.5 rounded-xl border border-slate-200 dark:border-slate-700 bg-transparent text-sm"
            />
            <input
              placeholder="State"
              value={profile.state}
              onChange={(e) => setProfile({ ...profile, state: e.target.value })}
              className="px-3.5 py-2.5 rounded-xl border border-slate-200 dark:border-slate-700 bg-transparent text-sm"
            />
            <input
              placeholder="Postal Code"
              value={profile.postalCode}
              onChange={(e) => setProfile({ ...profile, postalCode: e.target.value })}
              className="px-3.5 py-2.5 rounded-xl border border-slate-200 dark:border-slate-700 bg-transparent text-sm"
            />
          </div>

          <div className="flex flex-wrap gap-6 pt-2">
            <label className="inline-flex items-center gap-2 text-sm cursor-pointer">
              <input
                type="checkbox"
                checked={profile.darkMode}
                onChange={(e) => setProfile({ ...profile, darkMode: e.target.checked })}
                className="rounded accent-emerald-500"
              />
              <span>Prefer Dark Mode</span>
            </label>
            <label className="inline-flex items-center gap-2 text-sm cursor-pointer">
              <input
                type="checkbox"
                checked={profile.emailNotifications}
                onChange={(e) => setProfile({ ...profile, emailNotifications: e.target.checked })}
                className="rounded accent-emerald-500"
              />
              <span>Email Notifications</span>
            </label>
          </div>

          <button
            type="submit"
            disabled={savingProfile}
            className="px-6 py-2.5 rounded-xl bg-navy-900 dark:bg-emerald-500 text-white dark:text-navy-950 font-semibold text-sm"
          >
            {savingProfile ? 'Saving...' : 'Save Profile'}
          </button>
        </form>

        <div className="lg:col-span-5 space-y-6 h-fit">
          <div className="bg-white dark:bg-slate-900 rounded-2xl p-6 border border-slate-200 dark:border-slate-800 shadow-card space-y-3">
            <h2 className="text-base font-bold text-navy-900 dark:text-white">Interface Color Theme</h2>
            <p className="text-xs text-slate-500">
              Choose one of the four Finova palettes. Saved locally to match your preference across light and dark modes.
            </p>
            <ColorThemePicker variant="cards" />
          </div>

          <form
            onSubmit={handleChangePassword}
            className="bg-white dark:bg-slate-900 rounded-2xl p-6 border border-slate-200 dark:border-slate-800 shadow-card space-y-4"
          >
            <h2 className="text-base font-bold text-navy-900 dark:text-white">Change Password</h2>
            <p className="text-xs text-slate-500">
              Changing your password revokes all active refresh tokens and requires signing in again.
            </p>
            <div>
              <label className="text-xs font-medium text-slate-500">Current Password</label>
              <input
                type="password"
                required
                value={passwords.currentPassword}
                onChange={(e) => setPasswords({ ...passwords, currentPassword: e.target.value })}
                className="mt-1 w-full px-3.5 py-2.5 rounded-xl border border-slate-200 dark:border-slate-700 bg-transparent text-sm"
              />
            </div>
            <div>
              <label className="text-xs font-medium text-slate-500">New Password</label>
              <input
                type="password"
                required
                value={passwords.newPassword}
                onChange={(e) => setPasswords({ ...passwords, newPassword: e.target.value })}
                className="mt-1 w-full px-3.5 py-2.5 rounded-xl border border-slate-200 dark:border-slate-700 bg-transparent text-sm"
              />
            </div>
            <button
              type="submit"
              disabled={savingPassword}
              className="w-full py-2.5 rounded-xl bg-rose-600 hover:bg-rose-700 text-white font-semibold text-sm transition"
            >
              {savingPassword ? 'Updating...' : 'Update Password'}
            </button>
          </form>
        </div>
      </div>
    </DashboardLayout>
  )
}
