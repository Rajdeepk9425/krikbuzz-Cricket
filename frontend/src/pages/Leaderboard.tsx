import { useEffect, useState } from 'react'
import { useParams } from 'react-router-dom'
import { predictionApi } from '../api/client'
import { Card, SectionTitle, Spinner, EmptyState } from '../components/ui'
import type { LeaderboardRow } from '../types'

export default function Leaderboard() {
  const { id } = useParams<{ id: string }>()
  const [rows, setRows] = useState<LeaderboardRow[]>([])
  const [loading, setLoading] = useState(true)

  useEffect(() => {
    predictionApi
      .leaderboard(id!)
      .then((data) => setRows(data.leaderboard))
      .catch(() => {})
      .finally(() => setLoading(false))
  }, [id])

  if (loading) return <Spinner label="Loading leaderboard..." />

  const topThree = rows.slice(0, 3)
  const rest = rows.slice(3)

  return (
    <div className="space-y-4">
      <Card>
        <SectionTitle title="Cricket Champions Leaderboard" subtitle="Compete with cricket fans and track your ranking" />
        {rows.length === 0 ? (
          <EmptyState message="No predictions yet — be the first to score!" />
        ) : (
          <>
            {topThree.length > 0 && (
              <div className="grid grid-cols-3 gap-3 mb-4">
                {topThree.map((row, i) => (
                  <div
                    key={row.userId}
                    className={`rounded-2xl p-4 text-center border ${
                      i === 0
                        ? 'bg-pitch-500/10 border-pitch-500/40'
                        : 'bg-ink-850 border-white/10'
                    }`}
                  >
                    <div className="text-xs font-bold text-slate-400 mb-1">#{row.rank}</div>
                    <div className="font-bold truncate mb-1">{row.userName}</div>
                    <div className="text-xl font-black text-pitch-400">{row.totalPoints}</div>
                    <div className="text-[11px] text-slate-500">{row.accuracy.toFixed(1)}% accuracy</div>
                  </div>
                ))}
              </div>
            )}

            <div className="overflow-x-auto">
              <table className="w-full text-sm">
                <thead>
                  <tr className="text-xs text-slate-500 border-b border-white/10">
                    <th className="text-left py-2 px-2">#</th>
                    <th className="text-left py-2 px-2">User</th>
                    <th className="text-right py-2 px-2">Points</th>
                    <th className="text-right py-2 px-2">Correct</th>
                    <th className="text-right py-2 px-2">Predictions</th>
                    <th className="text-right py-2 px-2">Accuracy</th>
                  </tr>
                </thead>
                <tbody>
                  {rest.map((row) => (
                    <tr key={row.userId} className="border-b border-white/5 hover:bg-white/5">
                      <td className="py-2.5 px-2 font-bold text-slate-400">{row.rank}</td>
                      <td className="py-2.5 px-2 font-semibold">{row.userName}</td>
                      <td className="py-2.5 px-2 text-right font-bold text-pitch-400">{row.totalPoints}</td>
                      <td className="py-2.5 px-2 text-right text-slate-300">{row.correctCount}</td>
                      <td className="py-2.5 px-2 text-right text-slate-400">{row.predictionCount}</td>
                      <td className="py-2.5 px-2 text-right text-slate-400">{row.accuracy.toFixed(1)}%</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </>
        )}
      </Card>
    </div>
  )
}
