import { useEffect, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { LogOut, Trophy, MessageCircle, Activity } from 'lucide-react'
import { useAuth } from '../store/auth'
import { predictionApi } from '../api/client'
import { Card, SectionTitle, Stat, Spinner, EmptyState } from '../components/ui'
import type { LeaderboardRow } from '../types'

export default function Profile() {
  const navigate = useNavigate()
  const user = useAuth((s) => s.user)
  const logout = useAuth((s) => s.logout)
  const [rows, setRows] = useState<LeaderboardRow[]>([])
  const [loading, setLoading] = useState(true)

  useEffect(() => {
    predictionApi
      .leaderboard('demo')
      .then((data) => setRows(data.leaderboard.slice(0, 20)))
      .catch(() => {})
      .finally(() => setLoading(false))
  }, [])

  if (!user) {
    navigate('/login')
    return null
  }

  const myRank = rows.find((r) => r.userId === user.id)

  const handleLogout = () => {
    logout()
    navigate('/login')
  }

  return (
    <div className="space-y-4">
      <Card className="bg-gradient-to-br from-pitch-600/15 to-ink-900 border-pitch-500/25">
        <div className="flex items-center gap-4">
          <div className="grid place-items-center w-16 h-16 rounded-2xl bg-pitch-500/20 border border-pitch-500/40 text-2xl font-black text-pitch-400 shrink-0">
            {user.name.charAt(0).toUpperCase()}
          </div>
          <div className="min-w-0 flex-1">
            <h1 className="text-xl font-extrabold truncate">{user.name}</h1>
            <p className="text-sm text-slate-400 truncate">{user.email}</p>
            <div className="flex gap-2 mt-1">
              <span className={`chip ${user.role === 'ADMIN' ? 'border-amber-500/40 bg-amber-500/10 text-amber-300' : 'border-pitch-500/40 bg-pitch-500/10 text-pitch-400'}`}>
                {user.role}
              </span>
            </div>
          </div>
          <button onClick={handleLogout} className="btn-outline shrink-0">
            <LogOut size={16} /> Logout
          </button>
        </div>
      </Card>

      <div className="grid grid-cols-2 lg:grid-cols-4 gap-4">
        <Card className="bg-ink-850/60">
          <div className="flex items-center gap-2 mb-1">
            <Trophy size={16} className="text-pitch-400" />
            <span className="text-xs text-slate-400">Points</span>
          </div>
          <Stat label="Total" value={myRank?.totalPoints ?? 0} accent />
        </Card>
        <Card className="bg-ink-850/60">
          <div className="flex items-center gap-2 mb-1">
            <Trophy size={16} className="text-pitch-400" />
            <span className="text-xs text-slate-400">Rank</span>
          </div>
          <Stat label="Current" value={myRank ? `#${myRank.rank}` : '—'} />
        </Card>
        <Card className="bg-ink-850/60">
          <div className="flex items-center gap-2 mb-1">
            <Activity size={16} className="text-pitch-400" />
            <span className="text-xs text-slate-400">Correct</span>
          </div>
          <Stat label="Predictions" value={myRank?.correctCount ?? 0} />
        </Card>
        <Card className="bg-ink-850/60">
          <div className="flex items-center gap-2 mb-1">
            <MessageCircle size={16} className="text-pitch-400" />
            <span className="text-xs text-slate-400">Accuracy</span>
          </div>
          <Stat label="Accuracy" value={myRank ? `${myRank.accuracy.toFixed(1)}%` : '—'} />
        </Card>
      </div>

      <Card>
        <SectionTitle title="Global Leaderboard" subtitle="Your standing among all cricket fans" />
        {loading ? (
          <Spinner label="Loading leaderboard..." />
        ) : rows.length === 0 ? (
          <EmptyState message="No predictions yet — head to a match and start predicting!" />
        ) : (
          <div className="overflow-x-auto">
            <table className="w-full text-sm">
              <thead>
                <tr className="text-xs text-slate-500 border-b border-white/10">
                  <th className="text-left py-2 px-2">#</th>
                  <th className="text-left py-2 px-2">User</th>
                  <th className="text-right py-2 px-2">Points</th>
                  <th className="text-right py-2 px-2">Accuracy</th>
                </tr>
              </thead>
              <tbody>
                {rows.map((row) => (
                  <tr
                    key={row.userId}
                    className={`border-b border-white/5 ${row.userId === user.id ? 'bg-pitch-500/10' : 'hover:bg-white/5'}`}
                  >
                    <td className="py-2.5 px-2 font-bold text-pitch-400">{row.rank}</td>
                    <td className="py-2.5 px-2 font-semibold">
                      {row.userName}
                      {row.userId === user.id && <span className="text-xs text-slate-500 ml-1">(you)</span>}
                    </td>
                    <td className="py-2.5 px-2 text-right font-bold">{row.totalPoints}</td>
                    <td className="py-2.5 px-2 text-right text-slate-400">{row.accuracy.toFixed(1)}%</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </Card>
    </div>
  )
}
