import { useCallback, useEffect, useRef, useState } from 'react'
import { MatchSocket } from '../api/ws'
import { ballApi } from '../api/client'
import type { BallEvent, ChatMessageView, CommentaryEvent, Scoreboard } from '../types'

const MAX_BALLS = 300

/**
 * Live match state over WebSocket with reconnect + gap recovery.
 * Balls are kept in ascending seq order; a detected gap triggers a REST replay.
 */
export function useMatchSocket(matchId: string | undefined, enabled: boolean) {
  const [balls, setBalls] = useState<BallEvent[]>([])
  const [commentary, setCommentary] = useState<CommentaryEvent[]>([])
  const [chat, setChat] = useState<ChatMessageView[]>([])
  const [scoreboard, setScoreboard] = useState<Scoreboard | null>(null)
  const [status, setStatus] = useState<'idle' | 'connecting' | 'open' | 'closed'>('idle')

  const socketRef = useRef<MatchSocket | null>(null)
  const lastSeqRef = useRef(0)

  const upsertBall = useCallback((ball: BallEvent) => {
    if (ball.seq <= lastSeqRef.current) return // ignore duplicates
    if (ball.seq > lastSeqRef.current + 1) {
      // Gap detected: recover missed balls via the REST replay endpoint.
      ballApi
        .list(ball.matchId, lastSeqRef.current)
        .then((replay) => {
          replay.balls.forEach((b) => upsertBall(b))
        })
        .catch(() => {})
    }
    lastSeqRef.current = Math.max(lastSeqRef.current, ball.seq)
    setBalls((prev) => {
      const next = [...prev, ball]
      return next.length > MAX_BALLS ? next.slice(next.length - MAX_BALLS) : next
    })
  }, [])

  useEffect(() => {
    if (!matchId || !enabled) return

    const token = localStorage.getItem('krikbuzz.token')
    if (!token) return

    // Seed from REST so the first paint has history even before the socket opens.
    ballApi.list(matchId, 0).then((data) => {
      data.balls.forEach((b) => upsertBall(b))
      lastSeqRef.current = data.balls.reduce((max, b) => Math.max(max, b.seq), 0)
    }).catch(() => {})

    const socket = new MatchSocket(matchId, token, lastSeqRef.current, {
      onBall: upsertBall,
      onCommentary: (event) =>
        setCommentary((prev) => [...prev.slice(-199), event]),
      onChat: (message) => setChat((prev) => [...prev, message].slice(-200)),
      onMatch: (board) => setScoreboard(board as Scoreboard),
      onReady: (lastSeq) => {
        lastSeqRef.current = Math.max(lastSeqRef.current, lastSeq)
      },
      onStatus: (s) => setStatus(s === 'connecting' ? 'connecting' : s),
    })
    socketRef.current = socket
    socket.connect()

    return () => {
      socket.close()
      socketRef.current = null
    }
  }, [matchId, enabled, upsertBall])

  const prependChat = useCallback((messages: ChatMessageView[]) => {
    setChat((prev) => {
      const ids = new Set(prev.map((m) => m.id))
      const fresh = messages.filter((m) => !ids.has(m.id))
      return [...fresh, ...prev].slice(-200)
    })
  }, [])

  return { balls, commentary, chat, scoreboard, status, prependChat, lastSeq: lastSeqRef.current }
}
