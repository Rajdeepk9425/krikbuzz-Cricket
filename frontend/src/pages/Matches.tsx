import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { matchApi } from '../api/client'
import { Card, EmptyState, LiveBadge, Spinner } from '../components/ui'
import type { MatchSummary } from '../types'

const tabs = ['Live', 'Upcoming', 'Completed'] as const

export default function Matches() {
  const [matches, setMatches] = useState<MatchSummary[]>([])
  const [tab, setTab] = useState<(typeof tabs)[number]>('Live')
  const [loading, setLoading] = useState(true)

  useEffect(() => {
    matchApi
      .list()
      .then(setMatches)
      .catch(() => {})
      .finally(() => setLoading(false))
  }, [])

  const filtered = matches.filter((m) => m.status.toUpperCase() === tab.toUpperCase())

  return (
    <div className="space-y-4">
      <h1 className="text-xl font-extrabold">Matches</h1>

      <div className="flex gap-2">
        {tabs.map((t) => (
          <button
            key={t}
            onClick={() => setTab(t)}
            className={`px-4 py-2 rounded-xl text-sm font-semibold border transition-colors ${
              tab === t ? 'bg-pitch-500 text-ink-950 border-pitch-500' : 'bg-ink-850 text-slate-400 border-white/10'
            }`}
          >
            {t}
          </button>
        ))}
      </div>

      {loading ? (
        <Spinner label="Loading matches..." />
      ) : filtered.length === 0 ? (
        <EmptyState message={`No ${tab.toLowerCase()} matches right now.`} />
      ) : (
        <div className="grid sm:grid-cols-2 gap-4">
          {filtered.map((m) => (
            <Link key={m.id} to={`/match/${m.id}`} className="block">
              <Card className="h-full hover:border-pitch-500/40 transition-colors">
                <div className="flex items-center justify-between mb-3">
                  <p className="font-bold text-sm truncate">{m.title}</p>
                  {m.status === 'LIVE' ? <LiveBadge /> : <span className="text-xs text-slate-500">{m.format}</span>}
                </div>
                <div className="flex items-center justify-between">
                  <TeamBlock name={m.battingTeam} score={m.score} align="left" />
                  <span className="text-slate-600 font-bold">VS</span>
                  <TeamBlock name={m.bowlingTeam} align="right" />
                </div>
                <p className="text-xs text-slate-500 mt-3">{m.venue ?? 'Venue TBD'}</p>
              </Card>
            </Link>
          ))}
        </div>
      )}
    </div>
  )
}

function TeamBlock({
  name,
  score,
  align,
}: {
  name?: string | null
  score?: { runs: number; wickets: number; overs: string } | null
  align: 'left' | 'right'
}) {
  return (
    <div className={`flex flex-col ${align === 'right' ? 'items-end' : 'items-start'}`}>
      <span className="text-xs text-slate-400">{name}</span>
      {score ? (
        <span className="text-lg font-black">
          {score.runs}/{score.wickets}
          <span className="text-xs text-slate-500 font-normal ml-1">({score.overs} ov)</span>
        </span>
      ) : (
        <span className="text-sm text-slate-600">—</span>
      )}
    </div>
  )
}
