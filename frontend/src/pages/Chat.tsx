import { useEffect, useMemo, useState } from 'react'
import { useParams } from 'react-router-dom'
import { chatApi } from '../api/client'
import { useMatchSocket } from '../hooks/useMatchSocket'
import { Card, SectionTitle, EmptyState } from '../components/ui'
import type { ChatMessageView } from '../types'

export default function Chat() {
  const { id } = useParams<{ id: string }>()
  const socket = useMatchSocket(id, !!id)
  const [messages, setMessages] = useState<ChatMessageView[]>([])
  const [text, setText] = useState('')
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')

  const userId = useMemo(() => {
    try {
      const raw = localStorage.getItem('krikbuzz.user')
      return raw ? (JSON.parse(raw) as { id: string }).id : null
    } catch {
      return null
    }
  }, [])

  useEffect(() => {
    chatApi
      .messages(id!, 50)
      .then((data) => {
        setMessages(data.messages)
        socket.prependChat(data.messages)
      })
      .catch(() => {})
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [id])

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
      const message = await chatApi.send(id!, text.trim())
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
    <div className="space-y-4">
      <Card className="bg-gradient-to-br from-pitch-600/10 to-ink-900 border-pitch-500/20">
        <SectionTitle title="Fan Chat" subtitle="Discuss every moment with fellow fans" />
        <p className="text-xs text-slate-400">Community is moderated — keep it respectful. 5 messages per 10 seconds.</p>
      </Card>

      <Card className="flex flex-col h-[65vh]">
        <div className="flex-1 overflow-y-auto space-y-3 mb-3">
          {messages.length === 0 && <EmptyState message="Be the first to say something!" />}
          {messages.map((m) => (
            <div key={m.id} className={`flex ${m.userId === userId ? 'justify-end' : 'justify-start'}`}>
              <div
                className={`max-w-[78%] rounded-2xl px-3.5 py-2.5 animate-fade-in ${
                  m.userId === userId
                    ? 'bg-pitch-500/20 border border-pitch-500/30'
                    : 'bg-ink-850 border border-white/10'
                }`}
              >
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
      </Card>
    </div>
  )
}
