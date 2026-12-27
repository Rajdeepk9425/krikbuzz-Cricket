import { useEffect, useState } from 'react'
import { ShieldCheck, Cpu, Database, Activity, Radio } from 'lucide-react'
import { adminApi, simulatorApi } from '../api/client'
import { Card, SectionTitle, Stat, Spinner, ErrorState, LiveBadge, StatusBadge } from '../components/ui'
import type { AdminStats } from '../types'

export default function Admin() {
  const [stats, setStats] = useState<AdminStats | null>(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [simBusy, setSimBusy] = useState(false)

  const load = () => {
    adminApi
      .stats()
      .then(setStats)
      .catch((e) => setError((e as { response?: { data?: { message?: string } } }).response?.data?.message ?? 'Failed to load admin stats.'))
      .finally(() => setLoading(false))
  }

  useEffect(load, [])

  const toggleSimulator = async (action: 'start' | 'stop') => {
    if (!stats?.simulator.matchId) return
    setSimBusy(true)
    try {
      const updated = await simulatorApi.control(stats.simulator.matchId, action)
      setStats((prev) => (prev ? { ...prev, simulator: updated } : prev))
    } catch {
      load()
    } finally {
      setSimBusy(false)
    }
  }

  if (loading) return <Spinner label="Loading admin dashboard..." />
  if (error) return <ErrorState message={error} onRetry={load} />
  if (!stats) return <ErrorState message="No admin data available." />

  return (
    <div className="space-y-4">
      <Card className="bg-gradient-to-br from-pitch-600/15 to-ink-900 border-pitch-500/25">
        <div className="flex items-center gap-3">
          <div className="grid place-items-center w-11 h-11 rounded-2xl bg-pitch-500/20 border border-pitch-500/40">
            <ShieldCheck className="text-pitch-400" size={22} />
          </div>
          <div>
            <h1 className="text-xl font-extrabold">Admin Dashboard</h1>
            <p className="text-sm text-slate-400">Platform overview, simulator control and health</p>
          </div>
        </div>
      </Card>

      <div className="grid grid-cols-2 lg:grid-cols-3 gap-4">
        <Card className="bg-ink-850/60">
          <div className="flex items-center gap-2 mb-1">
            <Activity size={16} className="text-pitch-400" />
            <span className="text-xs text-slate-400">Registered Users</span>
          </div>
          <Stat label="Total" value={stats.totals.registeredUsers} accent />
        </Card>
        <Card className="bg-ink-850/60">
          <div className="flex items-center gap-2 mb-1">
            <Activity size={16} className="text-pitch-400" />
            <span className="text-xs text-slate-400">Matches</span>
          </div>
          <Stat label="Total" value={stats.totals.matches} accent />
        </Card>
        <Card className="bg-ink-850/60">
          <div className="flex items-center gap-2 mb-1">
            <Activity size={16} className="text-pitch-400" />
            <span className="text-xs text-slate-400">Balls Delivered</span>
          </div>
          <Stat label="Total" value={stats.totals.balls} accent />
        </Card>
        <Card className="bg-ink-850/60">
          <div className="flex items-center gap-2 mb-1">
            <Activity size={16} className="text-pitch-400" />
            <span className="text-xs text-slate-400">Predictions</span>
          </div>
          <Stat label="Total" value={stats.totals.predictions} accent />
        </Card>
        <Card className="bg-ink-850/60">
          <div className="flex items-center gap-2 mb-1">
            <Activity size={16} className="text-pitch-400" />
            <span className="text-xs text-slate-400">Chat Messages</span>
          </div>
          <Stat label="Total" value={stats.totals.chatMessages} accent />
        </Card>
        <Card className="bg-ink-850/60">
          <div className="flex items-center gap-2 mb-1">
            <Activity size={16} className="text-pitch-400" />
            <span className="text-xs text-slate-400">Leaderboard Entries</span>
          </div>
          <Stat label="Total" value={stats.totals.leaderboardEntries} accent />
        </Card>
      </div>

      <div className="grid lg:grid-cols-3 gap-4">
        <Card className="lg:col-span-2">
          <SectionTitle title="Demo Simulator Control" subtitle="Drive the always-live demo match" />
          <div className="flex items-center justify-between gap-3 rounded-xl bg-ink-850/60 border border-white/10 p-4">
            <div className="min-w-0">
              <div className="flex items-center gap-2 mb-1">
                {stats.simulator.running ? <LiveBadge /> : <StatusBadge status="IDLE" />}
                <span className="text-xs text-slate-500">match: {stats.simulator.matchId}</span>
              </div>
              <p className="text-xs text-slate-400">
                {stats.simulator.running ? 'Running' : 'Stopped'} · every {(stats.simulator.intervalMs / 1000).toFixed(1)}s ·
                last ball {stats.simulator.lastBallAt ? new Date(stats.simulator.lastBallAt).toLocaleTimeString() : '—'}
              </p>
            </div>
            <div className="flex gap-2 shrink-0">
              <button onClick={() => toggleSimulator('start')} disabled={simBusy || stats.simulator.running} className="btn-primary">
                Start
              </button>
              <button onClick={() => toggleSimulator('stop')} disabled={simBusy || !stats.simulator.running} className="btn-outline">
                Stop
              </button>
            </div>
          </div>
        </Card>

        <Card>
          <SectionTitle title="Service Health" />
          <div className="space-y-3">
            <HealthRow icon={Database} label="Database" value={stats.health.database} ok={stats.health.database === 'UP'} />
            <HealthRow icon={Radio} label="WebSocket" value={stats.health.websocket} ok={stats.health.websocket === 'UP'} />
            <HealthRow icon={Cpu} label="AI Provider" value={stats.health.aiProvider} ok={stats.health.aiProvider === 'fallback' || stats.health.aiRemoteEnabled} />
            <div className="flex items-center justify-between text-sm rounded-xl bg-ink-850/60 border border-white/10 px-3 py-2">
              <span className="text-slate-400">AI Remote</span>
              <span className={stats.health.aiRemoteEnabled ? 'text-pitch-400 font-semibold' : 'text-slate-500 font-semibold'}>
                {stats.health.aiRemoteEnabled ? 'Enabled' : 'Fallback only'}
              </span>
            </div>
          </div>
        </Card>
      </div>

      <Card>
        <SectionTitle title="Realtime Connections" />
        <div className="grid grid-cols-1 sm:grid-cols-3 gap-3">
          <Stat label="Live WebSocket connections" value={stats.realtime.websocketConnections} accent />
        </div>
      </Card>
    </div>
  )
}

function HealthRow({ icon: Icon, label, value, ok }: { icon: typeof Database; label: string; value: string; ok: boolean }) {
  return (
    <div className="flex items-center justify-between text-sm rounded-xl bg-ink-850/60 border border-white/10 px-3 py-2">
      <span className="flex items-center gap-2 text-slate-400">
        <Icon size={16} /> {label}
      </span>
      <span className={`font-semibold ${ok ? 'text-pitch-400' : 'text-amber-400'}`}>{value}</span>
    </div>
  )
}
