import type { ReactNode } from 'react'

export function Card({ children, className = '' }: { children: ReactNode; className?: string }) {
  return <div className={`card p-4 sm:p-5 ${className}`}>{children}</div>
}

export function SectionTitle({
  title,
  subtitle,
  action,
}: {
  title: string
  subtitle?: string
  action?: ReactNode
}) {
  return (
    <div className="flex items-end justify-between gap-3 mb-3">
      <div>
        <h2 className="text-base sm:text-lg font-bold text-white">{title}</h2>
        {subtitle && <p className="text-xs text-slate-400 mt-0.5">{subtitle}</p>}
      </div>
      {action}
    </div>
  )
}

export function LiveBadge({ label = 'LIVE' }: { label?: string }) {
  return (
    <span className="chip border-red-500/40 bg-red-500/10 text-red-400">
      <span className="live-dot animate-pulse-live" />
      {label}
    </span>
  )
}

export function StatusBadge({ status }: { status: string }) {
  if (status === 'LIVE') return <LiveBadge />
  if (status === 'COMPLETED') {
    return <span className="chip border-white/15 bg-white/5 text-slate-300">Completed</span>
  }
  return <span className="chip border-sky-500/40 bg-sky-500/10 text-sky-300">Upcoming</span>
}

export function Stat({ label, value, accent = false }: { label: string; value: ReactNode; accent?: boolean }) {
  return (
    <div className="text-center">
      <div className={`text-lg sm:text-2xl font-bold ${accent ? 'text-pitch-400' : 'text-white'}`}>{value}</div>
      <div className="text-[11px] uppercase tracking-wide text-slate-500 mt-0.5">{label}</div>
    </div>
  )
}

export function Spinner({ label }: { label?: string }) {
  return (
    <div className="flex items-center justify-center gap-2 py-8 text-slate-400">
      <span className="inline-block w-5 h-5 border-2 border-pitch-500/30 border-t-pitch-500 rounded-full animate-spin" />
      {label && <span className="text-sm">{label}</span>}
    </div>
  )
}

export function ErrorState({ message, onRetry }: { message: string; onRetry?: () => void }) {
  return (
    <div className="card p-6 text-center">
      <p className="text-red-400 text-sm mb-3">{message}</p>
      {onRetry && (
        <button onClick={onRetry} className="btn-primary">
          Retry
        </button>
      )}
    </div>
  )
}

export function EmptyState({ message }: { message: string }) {
  return (
    <div className="card p-6 text-center text-slate-500 text-sm">{message}</div>
  )
}

export function ConnectionPill({ status }: { status: string }) {
  const map: Record<string, { label: string; cls: string }> = {
    idle: { label: 'IDLE', cls: 'text-slate-500 border-white/10' },
    connecting: { label: 'CONNECTING', cls: 'text-amber-400 border-amber-500/40' },
    open: { label: 'LIVE', cls: 'text-pitch-400 border-pitch-500/40' },
    closed: { label: 'RECONNECTING', cls: 'text-red-400 border-red-500/40' },
  }
  const entry = map[status] ?? map.idle
  return <span className={`chip ${entry.cls} bg-black/30`}>{entry.label}</span>
}
