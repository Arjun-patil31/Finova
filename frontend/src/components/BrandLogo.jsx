export default function BrandLogo({ darkText = false, size = 'md' }) {
  const iconSize = size === 'sm' ? 'h-8 w-8' : 'h-9 w-9'
  const textSize = size === 'sm' ? 'text-lg' : 'text-xl'

  return (
    <div className="inline-flex items-center gap-2.5 select-none">
      <div
        className={`${iconSize} rounded-xl bg-gradient-to-br from-emerald-400 to-emerald-600 flex items-center justify-center shadow-sm shadow-emerald-500/30`}
      >
        <svg viewBox="0 0 24 24" className="w-5 h-5 text-navy-950" fill="none" stroke="currentColor" strokeWidth="2.4">
          <path d="M12 3L4 7v6c0 5 3.4 8.5 8 9.5 4.6-1 8-4.5 8-9.5V7l-8-4z" />
          <path d="M9 12l2 2 4-4" strokeLinecap="round" strokeLinejoin="round" />
        </svg>
      </div>
      <div className="leading-tight">
        <span
          className={`${textSize} font-bold tracking-tight ${
            darkText ? 'text-navy-900 dark:text-white' : 'text-white'
          }`}
        >
          Finova
        </span>
      </div>
    </div>
  )
}
