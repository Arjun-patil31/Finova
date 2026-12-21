import { createContext, useCallback, useContext, useEffect, useState } from 'react'
import api, { getStoredTokens, setStoredTokens } from '../lib/api'

const AuthContext = createContext(null)

const USER_STORAGE_KEY = 'finova_user'

export function getPrimaryRole(user) {
  const roles = user?.roles || []
  if (roles.includes('ADMIN')) return 'ADMIN'
  if (roles.includes('LOAN_OFFICER')) return 'LOAN_OFFICER'
  return 'CUSTOMER'
}

export function getDashboardRouteForUser(user) {
  const role = getPrimaryRole(user)
  if (role === 'ADMIN') return '/admin'
  if (role === 'LOAN_OFFICER') return '/officer'
  return '/dashboard'
}

export const COLOR_THEMES = [
  { id: 'emerald', name: 'Navy Emerald', accentHex: '#10b981', primaryHex: '#0a1628' },
  { id: 'sapphire', name: 'Ocean Sapphire', accentHex: '#06b6d4', primaryHex: '#0f1c3f' },
  { id: 'violet', name: 'Royal Violet', accentHex: '#8b5cf6', primaryHex: '#1f0c42' },
  { id: 'amber', name: 'Warm Gold', accentHex: '#f59e0b', primaryHex: '#181513' },
]

const COLOR_THEME_STORAGE_KEY = 'finova_color_theme'

export function AuthProvider({ children }) {
  const [user, setUser] = useState(() => {
    try {
      const cached = localStorage.getItem(USER_STORAGE_KEY)
      return cached ? JSON.parse(cached) : null
    } catch {
      return null
    }
  })
  const [loading, setLoading] = useState(() => Boolean(getStoredTokens()?.accessToken))
  const [darkMode, setDarkMode] = useState(() => {
    return localStorage.getItem('finova_dark_mode') === 'true'
  })
  const [colorTheme, setColorThemeState] = useState(() => {
    const saved = localStorage.getItem(COLOR_THEME_STORAGE_KEY)
    return COLOR_THEMES.some((t) => t.id === saved) ? saved : 'emerald'
  })

  useEffect(() => {
    const root = document.documentElement
    if (darkMode) {
      root.classList.add('dark')
    } else {
      root.classList.remove('dark')
    }
    localStorage.setItem('finova_dark_mode', String(darkMode))
  }, [darkMode])

  useEffect(() => {
    document.documentElement.setAttribute('data-color-theme', colorTheme)
    localStorage.setItem(COLOR_THEME_STORAGE_KEY, colorTheme)
  }, [colorTheme])

  const setColorTheme = (nextTheme) => {
    if (COLOR_THEMES.some((t) => t.id === nextTheme)) {
      setColorThemeState(nextTheme)
    }
  }

  const syncProfile = useCallback(async () => {
    const tokens = getStoredTokens()
    if (!tokens?.accessToken) {
      setLoading(false)
      return null
    }
    try {
      const res = await api.get('/users/me')
      const profile = res.data?.data
      setUser(profile)
      localStorage.setItem(USER_STORAGE_KEY, JSON.stringify(profile))
      if (typeof profile?.darkMode === 'boolean') {
        setDarkMode(profile.darkMode)
      }
      return profile
    } catch {
      setStoredTokens(null)
      localStorage.removeItem(USER_STORAGE_KEY)
      setUser(null)
      return null
    } finally {
      setLoading(false)
    }
  }, [])

  useEffect(() => {
    syncProfile()
  }, [syncProfile])

  const login = async (email, password) => {
    const res = await api.post('/auth/login', { email, password })
    const data = res.data?.data
    setStoredTokens({
      accessToken: data.accessToken,
      refreshToken: data.refreshToken,
    })
    setUser(data.user)
    localStorage.setItem(USER_STORAGE_KEY, JSON.stringify(data.user))
    if (typeof data.user?.darkMode === 'boolean') {
      setDarkMode(data.user.darkMode)
    }
    return data.user
  }

  const register = async (payload) => {
    const res = await api.post('/auth/register', payload)
    return res.data
  }

  const logout = async () => {
    const tokens = getStoredTokens()
    try {
      await api.post('/auth/logout', { refreshToken: tokens?.refreshToken || null })
    } catch {
      // Clear local session regardless of network outcome
    } finally {
      setStoredTokens(null)
      localStorage.removeItem(USER_STORAGE_KEY)
      setUser(null)
    }
  }

  const updateUserLocal = (updatedProfile) => {
    setUser(updatedProfile)
    localStorage.setItem(USER_STORAGE_KEY, JSON.stringify(updatedProfile))
    if (typeof updatedProfile?.darkMode === 'boolean') {
      setDarkMode(updatedProfile.darkMode)
    }
  }

  const toggleDarkMode = () => setDarkMode((prev) => !prev)

  return (
    <AuthContext.Provider
      value={{
        user,
        loading,
        darkMode,
        colorTheme,
        setColorTheme,
        colorThemes: COLOR_THEMES,
        isAuthenticated: Boolean(user && getStoredTokens()?.accessToken),
        login,
        register,
        logout,
        syncProfile,
        updateUserLocal,
        toggleDarkMode,
      }}
    >
      {children}
    </AuthContext.Provider>
  )
}

export function useAuth() {
  const ctx = useContext(AuthContext)
  if (!ctx) throw new Error('useAuth must be used inside AuthProvider')
  return ctx
}
