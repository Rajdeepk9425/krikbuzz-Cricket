import { useState } from 'react'
import { useParams } from 'react-router-dom'
import { Sparkles, Info } from 'lucide-react'
import { askApi } from '../api/client'
import { Card, SectionTitle } from '../components/ui'

const quickQuestions = [
  'Who is batting right now?',
  'What is the current run rate?',
  'How many wickets have fallen?',
  'Who is the top scorer?',
  'What is the required run rate?',
]

export default function AskAi() {
  const { id } = useParams<{ id: string }>()
  const [question, setQuestion] = useState('')
  const [answer, setAnswer] = useState<{ text: string; grounded: boolean; provider: string } | null>(null)
  const [busy, setBusy] = useState(false)

  const ask = async (q?: string) => {
    const questionText = (q ?? question).trim()
    if (!questionText || busy) return
    setBusy(true)
    setQuestion(questionText)
    try {
      const result = await askApi.ask(id!, questionText)
      setAnswer({ text: result.answer, grounded: result.grounded, provider: result.provider })
    } catch {
      setAnswer({ text: 'The match assistant is unavailable right now. Please try again.', grounded: false, provider: 'error' })
    } finally {
      setBusy(false)
    }
  }

  return (
    <div className="space-y-4">
      <Card className="bg-gradient-to-br from-pitch-600/15 to-ink-900 border-pitch-500/25">
        <div className="flex items-center gap-3">
          <div className="grid place-items-center w-11 h-11 rounded-2xl bg-pitch-500/20 border border-pitch-500/40">
            <Sparkles className="text-pitch-400" size={22} />
          </div>
          <div>
            <h1 className="text-xl font-extrabold">Ask the Match</h1>
            <p className="text-sm text-slate-400">Ask anything about this match — answers are grounded in live match data.</p>
          </div>
        </div>
      </Card>

      <Card>
        <SectionTitle title="Ask Your Question" subtitle="Grounded answers only — anything outside the match data is refused" />
        <div className="flex flex-wrap gap-2 mb-4">
          {quickQuestions.map((q) => (
            <button
              key={q}
              onClick={() => ask(q)}
              className="chip bg-ink-850 border-white/10 text-slate-300 hover:text-white"
            >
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

      <Card>
        <SectionTitle title="Examples of Good Questions" />
        <ul className="space-y-1.5 text-sm text-slate-400">
          <li>· How many runs have been scored this innings?</li>
          <li>· Who has taken the most wickets?</li>
          <li>· Which over is the match in right now?</li>
          <li>· What is the current momentum — good or bad?</li>
        </ul>
      </Card>
    </div>
  )
}
