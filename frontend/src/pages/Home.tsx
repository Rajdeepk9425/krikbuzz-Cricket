import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { matchApi, predictionApi, ballApi } from '../api/client'
import { Card, SectionTitle, LiveBadge, Spinner, EmptyState, Stat } from '../components/ui'
import type { BallEvent, LeaderboardRow, MatchSummary } from '../types'

export default function Home() {
  const [matches, setMatches] = useState<MatchSummary[]>([])
  const [loading, setLoading] = useState(true)
  const [latestBalls, setLatestBalls] = useState<BallEvent[]>([])
  const [leaderboard, setLeaderboard] = useState<LeaderboardRow[]>([])

  useEffect(() => {
    let active = true
    Promise.all([matchApi.list(), predictionApi.leaderboard('demo'), ballApi.list('demo', 0)])
      .then(([matchList, board, balls]) => {
        if (!active) return
        setMatches(matchList)
        setLeaderboard(board.leaderboard.slice(0, 5))
        setLatestBalls(balls.balls.slice(-8).reverse())
      })
      .catch(() => {})
      .finally(() => active && setLoading(false))
    return () => {
      active = false
    }
  }, [])

  const liveMatch = matches.find((m) => m.id === 'demo') ?? matches.find((m) => m.status === 'LIVE')

  if (loading) return <Spinner label="Loading Krikbuzz..." />

  return (
    <div className="space-y-5">
      {liveMatch && (
        <Card className="bg-gradient-to-br from-pitch-600/20 via-ink-900 to-ink-900 border-pitch-500/30">
          <div className="flex items-center justify-between mb-3">
            <LiveBadge />
            <span className="text-xs text-slate-400">{liveMatch.venue}</span>
          </div>
          <div className="grid grid-cols-2 gap-4">
            <div>
              <p className="text-xs uppercase tracking-wide text-slate-400">{liveMatch.battingTeam}</p>
              <p className="text-2xl font-black">{liveMatch.score?.runs ?? 0}<span className="text-base text-slate-400">/{liveMatch.score?.wickets ?? 0}</span></p>
              <p className="text-xs text-slate-400">{liveMatch.score?.overs ?? '0'} overs</p>
            </div>
            <div className="text-right">
              <p className="text-xs uppercase tracking-wide text-slate-400">{liveMatch.bowlingTeam}</p>
              <p className="text-2xl font-black text-slate-300">{liveMatch.score?.runRate.toFixed(2) ?? '0.00'}</p>
              <p className="text-xs text-slate-400">run rate</p>
            </div>
          </div>
          <div className="flex gap-2 mt-4">
            <Link to={`/match/${liveMatch.id}`} className="btn-primary flex-1 text-center">
              Follow Match
            </Link>
            <Link to={`/predict/${liveMatch.id}`} className="btn-ghost">
              Predict
            </Link>
          </div>
        </Card>
      )}

      <div className="grid lg:grid-cols-3 gap-5">
        <div className="lg:col-span-2 space-y-5">
          <Card>
            <SectionTitle
              title="Latest Ball-by-Ball"
              subtitle="Never miss a delivery"
              action={
                liveMatch ? (
                  <Link to={`/match/${liveMatch.id}`} className="text-xs text-pitch-400 font-semibold">
                    View all →
                  </Link>
                ) : undefined
              }
            />
            {latestBalls.length === 0 ? (
              <EmptyState message="Waiting for the first delivery of the demo match..." />
            ) : (
              <ol className="space-y-2">
                {latestBalls.map((ball) => (
                  <li key={ball.seq} className="flex items-center gap-3 text-sm animate-fade-in">
                    <span className="grid place-items-center w-12 h-8 rounded-lg bg-ink-850 border border-white/10 text-xs font-bold shrink-0">
                      {ball.over}.{ball.ballInOver}
                    </span>
                    <BallBadge ball={ball} />
                    <span className="text-slate-300 truncate">
                      {ball.batter} <span className="text-slate-500">| {ball.bowler}</span>
                    </span>
                    {ball.commentary && (
                      <span className="text-xs text-pitch-400/80 truncate hidden sm:inline">{ball.commentary}</span>
                    )}
                  </li>
                ))}
              </ol>
            )}
          </Card>

          <Card>
            <SectionTitle
              title="Live Matches"
              subtitle="Real-time scores and fixtures"
              action={
                <Link to="/matches" className="text-xs text-pitch-400 font-semibold">
                  All matches →
                </Link>
              }
            />
            <div className="space-y-3">
              {matches.map((m) => (
                <Link
                  key={m.id}
                  to={`/match/${m.id}`}
                  className="block rounded-xl border border-white/10 bg-ink-850/60 p-4 hover:border-pitch-500/40 transition-colors"
                >
                  <div className="flex items-center justify-between mb-2">
                    <p className="text-sm font-semibold truncate">{m.title}</p>
                    {m.status === 'LIVE' ? <LiveBadge /> : <span className="text-xs text-slate-500">{m.format}</span>}
                  </div>
                  <div className="flex items-center justify-between text-sm">
                    <span className="text-slate-300">{m.battingTeam}</span>
                    <span className="text-slate-500">vs</span>
                    <span className="text-slate-300">{m.bowlingTeam}</span>
                  </div>
                  {m.score && (
                    <div className="flex items-center justify-between mt-1 text-xs text-slate-400">
                      <span>{m.score.runs}/{m.score.wickets} ({m.score.overs} ov)</span>
                      <span>RR {m.score.runRate.toFixed(2)}</span>
                    </div>
                  )}
                </Link>
              ))}
            </div>
          </Card>
        </div>

        <div className="space-y-5">
          <Card>
            <SectionTitle
              title="Top Fans"
              subtitle="Prediction leaderboard"
              action={
                <Link to="/leaderboard/demo" className="text-xs text-pitch-400 font-semibold">
                  All →
                </Link>
              }
            />
            {leaderboard.length === 0 ? (
              <EmptyState message="No predictions yet — be the first!" />
            ) : (
              <ol className="space-y-2">
                {leaderboard.map((row) => (
                  <li key={row.userId} className="flex items-center gap-3 text-sm">
                    <span className="grid place-items-center w-7 h-7 rounded-lg bg-ink-850 border border-white/10 text-xs font-bold">
                      {row.rank}
                    </span>
                    <span className="font-semibold truncate flex-1">{row.userName}</span>
                    <span className="text-pitch-400 font-bold">{row.totalPoints} pts</span>
                  </li>
                ))}
              </ol>
            )}
          </Card>

          <Card className="bg-gradient-to-br from-sky-500/10 to-ink-900 border-sky-500/20">
            <h2 className="font-bold mb-1">Ask Krikbuzz AI</h2>
            <p className="text-xs text-slate-400 mb-3">
              Get grounded answers about the live match — scores, wickets, run rate and more.
            </p>
            <Link to="/ask/demo" className="btn-primary w-full">
              Ask the Match
            </Link>
          </Card>

          <Card className="bg-gradient-to-br from-pitch-500/10 to-ink-900 border-pitch-500/20">
            <h2 className="font-bold mb-1">Predict &amp; Win</h2>
            <p className="text-xs text-slate-400 mb-3">
              Predict the runs in the next over. 10 points for the right bucket, 3 for the adjacent one.
            </p>
            <Link to="/predict/demo" className="btn-primary w-full">
              Predict Now
            </Link>
          </Card>

          <Card>
            <SectionTitle title="Match Stats" />
            <div className="grid grid-cols-3 gap-2">
              <Stat label="Format" value={liveMatch?.format ?? 'T20'} />
              <Stat label="Overs" value={liveMatch?.score?.overs ?? '0'} />
              <Stat label="Run Rate" value={liveMatch?.score?.runRate?.toFixed(2) ?? '0.00'} accent />
            </div>
          </Card>
        </div>
      </div>
    </div>
  )
}

export function BallBadge({ ball }: { ball: BallEvent }) {
  if (ball.wicket) return <span className="chip border-red-500/40 bg-red-500/10 text-red-400 shrink-0">WICKET</span>
  if (ball.extraType === 'WIDE') return <span className="chip border-amber-500/40 bg-amber-500/10 text-amber-300 shrink-0">WIDE</span>
  if (ball.extraType === 'NO_BALL') return <span className="chip border-orange-500/40 bg-orange-500/10 text-orange-300 shrink-0">NO BALL</span>
  const runs = ball.runs + ball.extras
  const cls = runs === 4 ? 'border-pitch-500/40 bg-pitch-500/10 text-pitch-400' : runs === 6 ? 'border-sky-500/40 bg-sky-500/10 text-sky-300' : 'border-white/15 bg-white/5 text-slate-300'
  return <span className={`chip ${cls} shrink-0`}>{runs > 0 ? `${runs}` : 'dot'}</span>
}
