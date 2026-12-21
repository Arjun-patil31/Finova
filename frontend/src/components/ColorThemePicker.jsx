import { Check, Palette } from 'lucide-react'
import { useAuth } from '../context/AuthContext'

export default function ColorThemePicker({ variant = 'compact', surface = 'light' }) {
  const { colorTheme, setColorTheme, colorThemes } = useAuth()

  if (variant === 'cards') {
    return (
      <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
        {colorThemes.map((theme) => {
          const active = colorTheme === theme.id
          return (
            <button
              key={theme.id}
              type="button"
              onClick={() => setColorTheme(theme.id)}
              className={`flex items-center justify-between p-3.5 rounded-xl border text-left transition ${
                active
                  ? 'border-emerald-500 bg-emerald-500/10 ring-1 ring-emerald-500/40'
                  : 'border-slate-200 dark:border-slate-700 hover:border-slate-300 dark:hover:border-slate-600'
              }`}
            >
              <div className="flex items-center gap-3">
                <span className="inline-flex items-center -space-x-1.5">
                  <span
                    className="w-5 h-5 rounded-full border-2 border-white dark:border-slate-900 shadow-sm"
                    style={{ backgroundColor: theme.primaryHex }}
                  />
                  <span
                    className="w-5 h-5 rounded-full border-2 border-white dark:border-slate-900 shadow-sm"
                    style={{ backgroundColor: theme.accentHex }}
                  />
                </span>
                <div>
                  <p className="text-sm font-semibold text-navy-900 dark:text-white">{theme.name}</p>
                  <p className="text-[11px] text-slate-500 capitalize">{theme.id} palette</p>
                </div>
              </div>
              {active && (
                <span className="w-6 h-6 rounded-full bg-emerald-500 text-navy-950 flex items-center justify-center">
                  <Check className="w-3.5 h-3.5" />
                </span>
              )}
            </button>
          )
        })}
      </div>
    )
  }

  const wrapperClass =
    surface === 'dark'
      ? 'bg-white/10 border-white/15 text-slate-200'
      : 'bg-slate-100/90 dark:bg-slate-800/90 border-slate-200 dark:border-slate-700 text-slate-600 dark:text-slate-300'

  return (
    <div
      className={`inline-flex items-center gap-1.5 px-2.5 py-1.5 rounded-full border ${wrapperClass}`}
      role="group"
      aria-label="Choose accent color theme"
    >
      <Palette className="w-3.5 h-3.5 opacity-75 mr-0.5 hidden sm:block" />
      {colorThemes.map((theme) => {
        const active = colorTheme === theme.id
        return (
          <button
            key={theme.id}
            type="button"
            onClick={() => setColorTheme(theme.id)}
            title={`${theme.name} theme`}
            aria-label={`Switch to ${theme.name} theme`}
            aria-pressed={active}
            className={`w-4 h-4 rounded-full transition-transform ${
              active ? 'scale-110 ring-2 ring-offset-1 ring-emerald-400' : 'opacity-80 hover:opacity-100 hover:scale-105'
            }`}
            style={{ backgroundColor: theme.accentHex }}
          />
        )
      })}
    </div>
  )
}
