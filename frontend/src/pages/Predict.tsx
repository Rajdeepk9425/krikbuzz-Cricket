import { useEffect, useState } from 'react'
import { useParams } from 'react-router-dom'
import { predictionApi } from '../api/client'
import { Card, SectionTitle, Stat, Spinner, EmptyState } from '../components/ui'
import type { LeaderboardRow, PredictionState, PredictionView } from '../types'

export default function Predict() {
  const { id } = useParams<{ id: string }>()
  const [state, setState] = useState<PredictionState | null>(null)
  const [predictions, setPredictions] = useState<PredictionView[]>([])
  const [leaderboard, setLeaderboard] = useState<LeaderboardRow[]>([])
  const [bucket, setBucket] = useState('6-10')
  const [message, setMessage] = useState('')
  const [busy, setBusy] = useState(false)
  const [loading, setLoading] = useState(true)

  const load = () => {
    predictionApi
      .my(id!)
      .then((data) => {
        setState(data.state)
        setPredictions(data.predictions)
      })
      .catch(() => {})
      .finally(() => setLoading(false))
    predictionApi
      .leaderboard(id!)
      .then((data) => setLeaderboard(data.leaderboard.slice(0, 5)))
      .catch(() => {})
  }

  useEffect(load, [id])

  const submit = async () => {
    setBusy(true)
    setMessage('')
    try {
      await predictionApi.submit(id!, { innings: 1, over: state?.nextOver ?? 1, bucket })
      setMessage('Prediction submitted! It locks in when the over begins.')
      load()
    } catch (err: unknown) {
      const msg =
        err && typeof err === 'object' && 'response' in err
          ? (err as { response?: { data?: { message?: string } } }).response?.data?.message
              ?? 'Could not submit prediction.'
          : 'Could not submit prediction.'
      setMessage(msg)
    } finally {
      setBusy(false)
    }
  }

  if (loading) return <Spinner label="Loading predictions..." />

  return (
    <div className="space-y-4">
      <Card className="bg-gradient-to-br from-pitch-600/15 to-ink-900 border-pitch-500/25">
        <div className="flex items-center justify-between">
          <div>
            <h1 className="text-xl font-extrabold">Predict &amp; Win</h1>
            <p className="text-sm text-slate-400">Test your cricket knowledge — predict the next over and earn points.</p>
          </div>
          <div className="text-right">
            <div className="text-2xl font-black text-pitch-400">{state?.myPoints ?? 0}</div>
            <div className="text-xs text-slate-500">Your Points</div>
          </div>
        </div>
      </Card>

      <div className="grid lg:grid-cols-3 gap-4">
        <Card className="lg:col-span-2">
          <SectionTitle
            title="Next Over Prediction"
            subtitle={state ? `Coming up: Over ${state.nextOver}` : undefined}
          />
          <div className="grid grid-cols-3 gap-3 mb-4">
            {[
              { key: '0-5', label: '0-5', hint: 'Few runs' },
              { key: '6-10', label: '6-10', hint: 'Moderate' },
              { key: '11+', label: '11+', hint: 'Explosive' },
            ].map((b) => (
              <button
                key={b.key}
                onClick={() => setBucket(b.key)}
                className={`rounded-2xl py-4 border transition-colors ${
                  bucket === b.key
                    ? 'bg-pitch-500 text-ink-950 border-pitch-500'
                    : 'bg-ink-850 text-slate-300 border-white/10 hover:text-white'
                }`}
              >
                <div className="text-lg font-black">{b.label}</div>
                <div className={`text-[11px] ${bucket === b.key ? 'text-ink-950/70' : 'text-slate-500'}`}>{b.hint} runs</div>
              </button>
            ))}
          </div>
          <p className="text-sm text-slate-400 mb-3">How many runs will be scored in the next over?</p>
          <button onClick={submit} disabled={busy || !state?.open} className="btn-primary w-full">
            {busy ? 'Submitting...' : 'Submit Prediction'}
          </button>
          {message && <p className="text-sm text-pitch-400 mt-3">{message}</p>}

          <div className="mt-5 grid grid-cols-3 gap-3">
            <Stat label="Current Over" value={state?.currentOver ?? 0} />
            <Stat label="Next Over" value={state?.nextOver ?? 1} />
            <Stat label="Your Rank" value={state?.myRank ? `#${state.myRank}` : '—'} accent />
          </div>
        </Card>

        <div className="space-y-4">
          <Card>
            <SectionTitle title="Your Prediction History" />
            {predictions.length === 0 ? (
              <EmptyState message="No predictions yet." />
            ) : (
              <ol className="space-y-2 text-sm">
                {predictions.map((p) => (
                  <li key={p.id} className="flex items-center gap-2 rounded-xl bg-ink-850/60 px-3 py-2">
                    <span className="text-xs font-bold text-slate-400 shrink-0">Over {p.over}</span>
                    <span className="font-semibold flex-1">{p.bucket}</span>
                    <span
                      className={`chip ${
                        p.status === 'SCORED'
                          ? p.points === 10
                            ? 'border-pitch-500/40 bg-pitch-500/10 text-pitch-400'
                            : 'border-white/15 bg-white/5 text-slate-300'
                          : 'border-amber-500/40 bg-amber-500/10 text-amber-300'
                      }`}
                    >
                      {p.status === 'SCORED' ? `+${p.points} pts` : p.status}
                    </span>
                  </li>
                ))}
              </ol>
            )}
          </Card>

          <Card>
            <SectionTitle title="Leaderboard (Top 5)" />
            {leaderboard.length === 0 ? (
              <EmptyState message="No predictors yet." />
            ) : (
              <ol className="space-y-2 text-sm">
                {leaderboard.map((row) => (
                  <li key={row.userId} className="flex items-center gap-2">
                    <span className="grid place-items-center w-7 h-7 rounded-lg bg-ink-850 border border-white/10 text-xs font-bold">
                      {row.rank}
                    </span>
                    <span className="font-semibold flex-1 truncate">{row.userName}</span>
                    <span className="text-pitch-400 font-bold">{row.totalPoints}</span>
                  </li>
                ))}
              </ol>
            )}
          </Card>
        </div>
      </div>

      <Card>
        <SectionTitle title="Rules" />
        <ul className="space-y-1.5 text-sm text-slate-300">
          <li>· 10 points for the correct bucket.</li>
          <li>· 3 points for the adjacent bucket.</li>
          <li>· One prediction per fan per over.</li>
          <li>· Predictions lock when the over begins.</li>
        </ul>
      </Card>
    </div>
  )
}
