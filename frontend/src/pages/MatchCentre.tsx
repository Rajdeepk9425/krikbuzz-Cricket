import { useEffect, useMemo, useState } from 'react'
import { useParams } from 'react-router-dom'
import {
  LineChart,
  Line,
  XAxis,
  YAxis,
  Tooltip,
  ResponsiveContainer,
  CartesianGrid,
} from 'recharts'
import { Activity, ListChecks, MessageSquare, Sparkles, Trophy, MessageCircle, Info } from 'lucide-react'
import { useMatchSocket } from '../hooks/useMatchSocket'
import { askApi, chatApi, matchApi, predictionApi } from '../api/client'
import { BallBadge } from './Home'
import { Card, SectionTitle, LiveBadge, StatusBadge, Spinner, EmptyState, ConnectionPill, Stat } from '../components/ui'
import type { BallEvent, ChatMessageView, LeaderboardRow, PredictionState, PredictionView, Scoreboard } from '../types'

type Tab = 'overview' | 'scorecard' | 'balls' | 'commentary' | 'predictions' | 'leaderboard' | 'chat' | 'ask'

const tabs: { id: Tab; label: string; icon: typeof Activity }[] = [
  { id: 'overview', label: 'Overview', icon: Activity },
  { id: 'scorecard', label: 'Scorecard', icon: ListChecks },
  { id: 'balls', label: 'Ball by Ball', icon: Activity },
  { id: 'commentary', label: 'Commentary', icon: Sparkles },
  { id: 'predictions', label: 'Predictions', icon: MessageSquare },
  { id: 'leaderboard', label: 'Leaderboard', icon: Trophy },
  { id: 'chat', label: 'Fan Chat', icon: MessageCircle },
  { id: 'ask', label: 'Ask AI', icon: Sparkles },
]

export default function MatchCentre() {
  const { id } = useParams<{ id: string }>()
  const match = useMatchSocket(id, !!id)
  const [board, setBoard] = useState<Scoreboard | null>(null)
  const [tab, setTab] = useState<Tab>('overview')
  const [loading, setLoading] = useState(true)

  useEffect(() => {
    if (!id) return
    matchApi
      .get(id)
      .then((data) => setBoard(data.scoreboard))
      .catch(() => {})
      .finally(() => setLoading(false))
  }, [id])

  useEffect(() => {
    if (match.scoreboard) setBoard(match.scoreboard)
  }, [match.scoreboard])

  const innings = board?.innings?.[0]

  return (
    <div className="space-y-4">
      {loading && !board ? (
        <Spinner label="Loading match..." />
      ) : (
        <>
          <Card>
            <div className="flex items-start justify-between gap-3 mb-4">
              <div className="min-w-0">
                <div className="flex items-center gap-2 mb-1">
                  {board?.status === 'LIVE' ? <LiveBadge /> : <StatusBadge status={board?.status ?? 'UPCOMING'} />}
                  <span className="text-xs text-slate-400">{board?.format}</span>
                </div>
                <h1 className="text-lg font-extrabold truncate">{board?.title ?? id}</h1>
                <p className="text-xs text-slate-500">{board?.venue ?? 'Venue TBD'}</p>
              </div>
              <ConnectionPill status={match.status} />
            </div>

            {innings && (
              <div className="grid grid-cols-2 sm:grid-cols-4 gap-4">
                <Stat label={`${innings.battingTeam} runs`} value={`${innings.runs}/${innings.wickets}`} accent />
                <Stat label="Overs" value={innings.overs} />
                <Stat label="Run Rate" value={innings.runRate.toFixed(2)} />
                <Stat
                  label="Required"
                  value={innings.requiredRuns != null ? `${innings.requiredRuns} rpo` : '—'}
                />
              </div>
            )}

            {board?.batter && (
              <p className="text-xs text-slate-400 mt-3">
                Batter: <span className="text-slate-200 font-semibold">{board.batter}</span> · Bowler:{' '}
                <span className="text-slate-200 font-semibold">{board.bowler}</span>
              </p>
            )}
          </Card>

          <div className="flex gap-1.5 overflow-x-auto pb-1">
            {tabs.map((t) => (
              <button
                key={t.id}
                onClick={() => setTab(t.id)}
                className={`flex items-center gap-1.5 px-3.5 py-2 rounded-xl text-xs font-semibold whitespace-nowrap border transition-colors ${
                  tab === t.id
                    ? 'bg-pitch-500 text-ink-950 border-pitch-500'
                    : 'bg-ink-850 text-slate-400 border-white/10 hover:text-white'
                }`}
              >
                <t.icon size={14} /> {t.label}
              </button>
            ))}
          </div>

          {tab === 'overview' && <OverviewTab board={board} balls={match.balls} />}
          {tab === 'scorecard' && <ScorecardTab board={board} balls={match.balls} />}
          {tab === 'balls' && <BallFeedTab balls={match.balls} commentary={match.commentary} />}
          {tab === 'commentary' && <CommentaryTab balls={match.balls} commentary={match.commentary} />}
          {tab === 'predictions' && <PredictionsTab matchId={id!} />}
          {tab === 'leaderboard' && <LeaderboardTab matchId={id!} />}
          {tab === 'chat' && <ChatTab matchId={id!} socket={match} />}
          {tab === 'ask' && <AskTab matchId={id!} />}
        </>
      )}
    </div>
  )
}

function OverviewTab({ board, balls }: { board: Scoreboard | null; balls: BallEvent[] }) {
  const runRateData = useMemo(() => {
    const points: { over: string; runs: number }[] = []
    let runs = 0
    let legal = 0
    balls.forEach((b) => {
      if (!b.legal) return
      legal += 1
      runs += b.runs + b.extras
      if (legal % 6 === 0 || legal === balls.filter((x) => x.legal).length) {
        points.push({ over: `${Math.floor(legal / 6)}.${legal % 6 || 6}`, runs })
      }
    })
    return points
  }, [balls])

  return (
    <div className="grid lg:grid-cols-3 gap-4">
      <Card className="lg:col-span-2">
        <SectionTitle title="Run Rate Graph" subtitle="Runs scored per completed over" />
        {runRateData.length < 2 ? (
          <EmptyState message="Waiting for more deliveries to build the graph..." />
        ) : (
          <ResponsiveContainer width="100%" height={240}>
            <LineChart data={runRateData}>
              <CartesianGrid strokeDasharray="3 3" stroke="#1f294a" />
              <XAxis dataKey="over" stroke="#64748b" fontSize={12} />
              <YAxis stroke="#64748b" fontSize={12} allowDecimals={false} />
              <Tooltip
                contentStyle={{ background: '#0b1020', border: '1px solid #1f294a', borderRadius: 12 }}
                labelStyle={{ color: '#94a3b8' }}
              />
              <Line type="monotone" dataKey="runs" stroke="#10b981" strokeWidth={3} dot={{ r: 3, fill: '#10b981' }} />
            </LineChart>
          </ResponsiveContainer>
        )}
      </Card>

      <Card>
        <SectionTitle title="Match Info" />
        <dl className="space-y-2 text-sm">
          <InfoRow label="Format" value={board?.format ?? '—'} />
          <InfoRow label="Venue" value={board?.venue ?? '—'} />
          <InfoRow label="Batting" value={board?.battingTeam ?? '—'} />
          <InfoRow label="Bowling" value={board?.bowlingTeam ?? '—'} />
          <InfoRow label="Target" value={board?.targetRuns != null ? String(board.targetRuns) : '—'} />
          <InfoRow label="Deliveries" value={String(board?.totalBalls ?? balls.length)} />
        </dl>
      </Card>
    </div>
  )
}

function ScorecardTab({ board, balls }: { board: Scoreboard | null; balls: BallEvent[] }) {
  const topScorers = useMemo(() => {
    const map = new Map<string, number>()
    balls.forEach((b) => map.set(b.batter, (map.get(b.batter) ?? 0) + b.runs))
    return [...map.entries()].sort((a, b) => b[1] - a[1]).slice(0, 5)
  }, [balls])

  const topBowlers = useMemo(() => {
    const map = new Map<string, number>()
    balls.forEach((b) => {
      if (b.wicket) map.set(b.bowler, (map.get(b.bowler) ?? 0) + 1)
    })
    return [...map.entries()].sort((a, b) => b[1] - a[1]).slice(0, 5)
  }, [balls])

  return (
    <div className="grid lg:grid-cols-2 gap-4">
      <Card>
        <SectionTitle title="Innings" />
        {board?.innings?.length ? (
          <div className="overflow-x-auto">
            <table className="w-full text-sm">
              <thead>
                <tr className="text-xs text-slate-500 border-b border-white/10">
                  <th className="text-left py-2 px-2">Inns</th>
                  <th className="text-left py-2 px-2">Batting</th>
                  <th className="text-left py-2 px-2">Bowling</th>
                  <th className="text-right py-2 px-2">R/W</th>
                  <th className="text-right py-2 px-2">Overs</th>
                  <th className="text-right py-2 px-2">RR</th>
                </tr>
              </thead>
              <tbody>
                {board.innings.map((inn) => (
                  <tr key={inn.innings} className="border-b border-white/5">
                    <td className="py-2 px-2">{inn.innings}</td>
                    <td className="py-2 px-2">{inn.battingTeam}</td>
                    <td className="py-2 px-2">{inn.bowlingTeam}</td>
                    <td className="py-2 px-2 text-right">{inn.runs}/{inn.wickets}</td>
                    <td className="py-2 px-2 text-right">{inn.overs}</td>
                    <td className="py-2 px-2 text-right">{inn.runRate.toFixed(2)}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        ) : (
          <EmptyState message="No innings data yet." />
        )}
      </Card>

      <div className="grid sm:grid-cols-2 gap-4">
        <Card>
          <SectionTitle title="Top Scorers" />
          {topScorers.length === 0 ? (
            <EmptyState message="No scoring yet." />
          ) : (
            <ol className="space-y-2 text-sm">
              {topScorers.map(([name, runs], i) => (
                <li key={name} className="flex items-center gap-2">
                  <span className="w-5 text-slate-500">{i + 1}.</span>
                  <span className="font-semibold flex-1 truncate">{name}</span>
                  <span className="text-pitch-400 font-bold">{runs}</span>
                </li>
              ))}
            </ol>
          )}
        </Card>
        <Card>
          <SectionTitle title="Top Wicket Takers" />
          {topBowlers.length === 0 ? (
            <EmptyState message="No wickets yet." />
          ) : (
            <ol className="space-y-2 text-sm">
              {topBowlers.map(([name, wickets], i) => (
                <li key={name} className="flex items-center gap-2">
                  <span className="w-5 text-slate-500">{i + 1}.</span>
                  <span className="font-semibold flex-1 truncate">{name}</span>
                  <span className="text-red-400 font-bold">{wickets}</span>
                </li>
              ))}
            </ol>
          )}
        </Card>
      </div>
    </div>
  )
}

function BallFeedTab({ balls, commentary }: { balls: BallEvent[]; commentary: { seq: number; content: string }[] }) {
  const commentaryBySeq = useMemo(() => {
    const map = new Map<number, string>()
    commentary.forEach((c) => map.set(c.seq, c.content))
    return map
  }, [commentary])

  if (balls.length === 0) {
    return <EmptyState message="Waiting for the first delivery..." />
  }

  return (
    <Card>
      <SectionTitle title="Ball-by-Ball" subtitle="Chronological live timeline" />
      <ol className="space-y-1.5 max-h-[60vh] overflow-y-auto pr-1">
        {balls.map((ball) => (
          <li key={ball.seq} className="animate-fade-in">
            <div className="flex items-center gap-3 rounded-xl px-3 py-2 hover:bg-white/5">
              <span className="grid place-items-center w-12 h-9 rounded-lg bg-ink-850 border border-white/10 text-xs font-bold shrink-0">
                {ball.over}.{ball.ballInOver}
              </span>
              <BallBadge ball={ball} />
              <div className="min-w-0 flex-1">
                <p className="text-sm">
                  <span className="font-semibold">{ball.batter}</span>
                  <span className="text-slate-500"> to </span>
                  <span className="font-semibold">{ball.bowler}</span>
                  {ball.extraType !== 'NONE' && (
                    <span className="text-xs text-amber-400 ml-1">({ball.extraType})</span>
                  )}
                </p>
                {(ball.commentary ?? commentaryBySeq.get(ball.seq)) && (
                  <p className="text-xs text-pitch-400/80 truncate">
                    {ball.commentary ?? commentaryBySeq.get(ball.seq)}
                  </p>
                )}
              </div>
            </div>
          </li>
        ))}
      </ol>
    </Card>
  )
}

function CommentaryTab({ balls, commentary }: { balls: BallEvent[]; commentary: { seq: number; content: string }[] }) {
  const lines = useMemo(() => {
    const bySeq = new Map(commentary.map((c) => [c.seq, c.content]))
    return balls
      .filter((b) => b.commentary ?? bySeq.has(b.seq))
      .map((b) => ({
        seq: b.seq,
        over: `${b.over}.${b.ballInOver}`,
        batter: b.batter,
        bowler: b.bowler,
        runs: b.runs + b.extras,
        text: b.commentary ?? bySeq.get(b.seq) ?? '',
      }))
      .reverse()
  }, [balls, commentary])

  if (lines.length === 0) {
    return <EmptyState message="AI commentary will appear here for every delivery." />
  }

  return (
    <Card>
      <SectionTitle title="AI Commentary" subtitle="One grounded line per ball" />
      <ol className="space-y-3">
        {lines.map((line) => (
          <li key={line.seq} className="animate-fade-in">
            <div className="flex items-center gap-2 text-xs text-slate-500 mb-1">
              <span className="font-bold text-pitch-400">{line.over}</span>
              <span>· {line.batter} vs {line.bowler} · {line.runs} run{line.runs === 1 ? '' : 's'}</span>
            </div>
            <p className="text-sm text-slate-200">{line.text}</p>
          </li>
        ))}
      </ol>
    </Card>
  )
}

function PredictionsTab({ matchId }: { matchId: string }) {
  const [state, setState] = useState<PredictionState | null>(null)
  const [predictions, setPredictions] = useState<PredictionView[]>([])
  const [bucket, setBucket] = useState('6-10')
  const [message, setMessage] = useState('')
  const [busy, setBusy] = useState(false)

  const load = () => {
    predictionApi
      .my(matchId)
      .then((data) => {
        setState(data.state)
        setPredictions(data.predictions)
      })
      .catch(() => {})
  }

  useEffect(load, [matchId])

  const submit = async () => {
    setBusy(true)
    setMessage('')
    try {
      await predictionApi.submit(matchId, { innings: 1, over: state?.nextOver ?? 1, bucket })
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

  return (
    <div className="grid lg:grid-cols-2 gap-4">
      <Card>
        <SectionTitle
          title="Next Over Prediction"
          subtitle={state ? `Coming up: Over ${state.nextOver}` : undefined}
        />
        <div className="grid grid-cols-3 gap-2 mb-4">
          {['0-5', '6-10', '11+'].map((b) => (
            <button
              key={b}
              onClick={() => setBucket(b)}
              className={`rounded-xl py-3 font-bold border transition-colors ${
                bucket === b
                  ? 'bg-pitch-500 text-ink-950 border-pitch-500'
                  : 'bg-ink-850 text-slate-300 border-white/10 hover:text-white'
              }`}
            >
              {b}
            </button>
          ))}
        </div>
        <p className="text-xs text-slate-400 mb-3">How many runs will be scored in the next over?</p>
        <button onClick={submit} disabled={busy || !state?.open} className="btn-primary w-full">
          {busy ? 'Submitting...' : 'Submit Prediction'}
        </button>
        {message && <p className="text-xs text-pitch-400 mt-2">{message}</p>}

        <div className="mt-4 grid grid-cols-3 gap-2 text-center">
          <Stat label="Your Points" value={state?.myPoints ?? 0} accent />
          <Stat label="Your Rank" value={state?.myRank ? `#${state.myRank}` : '—'} />
          <Stat label="Current Over" value={state?.currentOver ?? 0} />
        </div>
      </Card>

      <Card>
        <SectionTitle title="Your Prediction History" />
        {predictions.length === 0 ? (
          <EmptyState message="No predictions yet for this match." />
        ) : (
          <ol className="space-y-2 text-sm">
            {predictions.map((p) => (
              <li key={p.id} className="flex items-center gap-3 rounded-xl bg-ink-850/60 px-3 py-2">
                <span className="grid place-items-center w-16 h-8 rounded-lg bg-ink-850 border border-white/10 text-xs font-bold shrink-0">
                  Over {p.over}
                </span>
                <span className="font-semibold">{p.bucket} runs</span>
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
        <div className="mt-4 text-xs text-slate-500 space-y-1">
          <p>· 10 points for the correct bucket, 3 for the adjacent one.</p>
          <p>· One prediction per fan per over. Predictions lock when the over begins.</p>
        </div>
      </Card>
    </div>
  )
}

function LeaderboardTab({ matchId }: { matchId: string }) {
  const [rows, setRows] = useState<LeaderboardRow[]>([])
  const [loading, setLoading] = useState(true)

  const load = () => {
    predictionApi
      .leaderboard(matchId)
      .then((data) => setRows(data.leaderboard))
      .catch(() => {})
      .finally(() => setLoading(false))
  }

  useEffect(load, [matchId])

  if (loading) return <Spinner label="Loading leaderboard..." />

  return (
    <Card>
      <SectionTitle title="Cricket Champions Leaderboard" subtitle="Ranked by prediction points" />
      {rows.length === 0 ? (
        <EmptyState message="No predictions yet — the leaderboard is waiting for you!" />
      ) : (
        <div className="overflow-x-auto">
          <table className="w-full text-sm">
            <thead>
              <tr className="text-xs text-slate-500 border-b border-white/10">
                <th className="text-left py-2 px-2">#</th>
                <th className="text-left py-2 px-2">User</th>
                <th className="text-right py-2 px-2">Points</th>
                <th className="text-right py-2 px-2">Correct</th>
                <th className="text-right py-2 px-2">Accuracy</th>
              </tr>
            </thead>
            <tbody>
              {rows.map((row) => (
                <tr key={row.userId} className="border-b border-white/5 hover:bg-white/5">
                  <td className="py-2.5 px-2 font-bold text-pitch-400">{row.rank}</td>
                  <td className="py-2.5 px-2 font-semibold">{row.userName}</td>
                  <td className="py-2.5 px-2 text-right font-bold">{row.totalPoints}</td>
                  <td className="py-2.5 px-2 text-right text-slate-300">{row.correctCount}</td>
                  <td className="py-2.5 px-2 text-right text-slate-400">{row.accuracy.toFixed(1)}%</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </Card>
  )
}

function ChatTab({ matchId, socket }: { matchId: string; socket: ReturnType<typeof useMatchSocket> }) {
  const [messages, setMessages] = useState<ChatMessageView[]>([])
  const [text, setText] = useState('')
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')

  const currentUserId = useMemo(() => {
    try {
      const raw = localStorage.getItem('krikbuzz.user')
      return raw ? (JSON.parse(raw) as { id: string }).id : null
    } catch {
      return null
    }
  }, [])

  useEffect(() => {
    chatApi
      .messages(matchId, 50)
      .then((data) => {
        setMessages(data.messages)
        socket.prependChat(data.messages)
      })
      .catch(() => {})
  }, [matchId, socket])

  useEffect(() => {
    socket.prependChat(socket.chat)
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [socket.chat])

  const send = async (e: React.FormEvent) => {
    e.preventDefault()
    if (!text.trim() || busy) return
    setBusy(true)
    setError('')
    try {
      const message = await chatApi.send(matchId, text.trim())
      setMessages((prev) => [...prev, message])
      setText('')
    } catch (err: unknown) {
      const status = (err as { response?: { status?: number; data?: { message?: string } } }).response?.status
      const msg = (err as { response?: { data?: { message?: string } } }).response?.data?.message
      if (status === 422) setError(msg ?? 'Your message was blocked by moderation.')
      else if (status === 429) setError(msg ?? 'Rate limit reached: 5 messages per 10 seconds.')
      else setError('Could not send message.')
    } finally {
      setBusy(false)
    }
  }

  return (
    <Card className="flex flex-col h-[60vh]">
      <SectionTitle title="Fan Chat" subtitle="Discuss every moment — moderated community" />
      <div className="flex-1 overflow-y-auto space-y-3 mb-3">
        {messages.length === 0 && <EmptyState message="Be the first to say something!" />}
        {messages.map((m) => (
          <div key={m.id} className={`flex ${m.userId === currentUserId ? 'justify-end' : 'justify-start'}`}>
            <div className={`max-w-[75%] rounded-2xl px-3.5 py-2 animate-fade-in ${
              m.userId === currentUserId
                ? 'bg-pitch-500/20 border border-pitch-500/30'
                : 'bg-ink-850 border border-white/10'
            }`}>
              <p className="text-[11px] text-slate-500 mb-0.5">{m.userName}</p>
              <p className="text-sm text-slate-100 whitespace-pre-wrap break-words">{m.text}</p>
            </div>
          </div>
        ))}
      </div>
      <form onSubmit={send} className="flex gap-2">
        <input
          className="input flex-1"
          placeholder="Type your message..."
          value={text}
          onChange={(e) => setText(e.target.value)}
          maxLength={1000}
        />
        <button type="submit" disabled={busy || !text.trim()} className="btn-primary shrink-0">
          {busy ? '...' : 'Send'}
        </button>
      </form>
      {error && <p className="text-xs text-red-400 mt-2">{error}</p>}
      <p className="text-[11px] text-slate-600 mt-2">You can send only 5 messages in 10 seconds. Be respectful.</p>
    </Card>
  )
}

function AskTab({ matchId }: { matchId: string }) {
  const [question, setQuestion] = useState('')
  const [answer, setAnswer] = useState<{ text: string; grounded: boolean; provider: string } | null>(null)
  const [busy, setBusy] = useState(false)

  const quickQuestions = ['Who is batting right now?', 'What is the current run rate?', 'How many wickets have fallen?', 'Who is the top scorer?']

  const ask = async (q?: string) => {
    const questionText = (q ?? question).trim()
    if (!questionText || busy) return
    setBusy(true)
    setQuestion(questionText)
    try {
      const result = await askApi.ask(matchId, questionText)
      setAnswer({ text: result.answer, grounded: result.grounded, provider: result.provider })
    } catch {
      setAnswer({ text: 'The match assistant is unavailable right now. Please try again.', grounded: false, provider: 'error' })
    } finally {
      setBusy(false)
    }
  }

  return (
    <Card>
      <SectionTitle title="Ask the Match" subtitle="Grounded answers from stored match data" />
      <div className="flex flex-wrap gap-2 mb-4">
        {quickQuestions.map((q) => (
          <button key={q} onClick={() => ask(q)} className="chip bg-ink-850 border-white/10 text-slate-300 hover:text-white">
            {q}
          </button>
        ))}
      </div>
      <div className="flex gap-2 mb-4">
        <input
          className="input flex-1"
          placeholder="Ask anything about the match..."
          value={question}
          onChange={(e) => setQuestion(e.target.value)}
          onKeyDown={(e) => e.key === 'Enter' && ask()}
        />
        <button onClick={() => ask()} disabled={busy} className="btn-primary shrink-0">
          {busy ? 'Analyzing...' : 'Ask'}
        </button>
      </div>
      {answer && (
        <div className="rounded-xl bg-ink-850 border border-white/10 p-4 animate-fade-in">
          <p className="text-sm text-slate-100 whitespace-pre-wrap">{answer.text}</p>
          <p className="text-[11px] text-slate-500 mt-2 flex items-center gap-1">
            <Info size={12} />
            Source: based on stored match statistics · provider: {answer.provider}
          </p>
        </div>
      )}
    </Card>
  )
}

function InfoRow({ label, value }: { label: string; value: string }) {
  return (
    <div className="flex justify-between gap-3">
      <dt className="text-slate-500">{label}</dt>
      <dd className="font-semibold text-slate-200 text-right">{value}</dd>
    </div>
  )
}
