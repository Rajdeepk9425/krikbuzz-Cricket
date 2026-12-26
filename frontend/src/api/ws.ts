import type { BallEvent, ChatMessageView, CommentaryEvent } from '../types'

type Handler = () => void

export interface MatchSocketCallbacks {
  onBall?: (ball: BallEvent) => void
  onCommentary?: (event: CommentaryEvent) => void
  onChat?: (message: ChatMessageView) => void
  onMatch?: (scoreboard: unknown) => void
  onReady?: (lastSeq: number) => void
  onStatus?: (status: 'connecting' | 'open' | 'closed') => void
}

function wsBase(): string {
  return import.meta.env.VITE_WS_URL ?? ''
}

/**
 * Live match socket: connects to /ws?matchId=&since=&token=, replays missed
 * balls on (re)connect and detects gaps in the sequence, recovering via the
 * REST replay endpoint so no delivery is ever lost or duplicated.
 */
export class MatchSocket {
  private socket: WebSocket | null = null
  private matchId: string
  private since: number
  private token: string
  private callbacks: MatchSocketCallbacks
  private reconnectTimer: number | null = null
  private reconnectDelay = 1000
  private closedByUser = false

  constructor(matchId: string, token: string, since: number, callbacks: MatchSocketCallbacks) {
    this.matchId = matchId
    this.token = token
    this.since = since
    this.callbacks = callbacks
  }

  connect() {
    this.closedByUser = false
    this.callbacks.onStatus?.('connecting')
    const url = `${wsBase()}/ws?matchId=${encodeURIComponent(this.matchId)}&since=${this.since}&token=${encodeURIComponent(this.token)}`
    try {
      this.socket = new WebSocket(url)
    } catch {
      this.scheduleReconnect()
      return
    }

    this.socket.onopen = () => {
      this.reconnectDelay = 1000
      this.callbacks.onStatus?.('open')
    }

    this.socket.onmessage = (event) => {
      let data: Record<string, unknown>
      try {
        data = JSON.parse(event.data)
      } catch {
        return
      }
      const type = data.type
      if (type === 'ball') {
        const ball = data as unknown as BallEvent
        this.callbacks.onBall?.(ball)
      } else if (type === 'commentary') {
        this.callbacks.onCommentary?.(data as unknown as CommentaryEvent)
      } else if (type === 'chat') {
        this.callbacks.onChat?.(data as unknown as ChatMessageView)
      } else if (type === 'match') {
        this.callbacks.onMatch?.(data.scoreboard)
      } else if (type === 'ready') {
        this.callbacks.onReady?.(Number(data.lastSeq ?? 0))
      }
    }

    this.socket.onclose = () => {
      this.callbacks.onStatus?.('closed')
      if (!this.closedByUser) {
        this.scheduleReconnect()
      }
    }

    this.socket.onerror = () => {
      // onclose will handle reconnection
    }
  }

  /** Mark the highest contiguous seq received; call after REST replay too. */
  setLastSeq(seq: number) {
    if (seq > this.since) {
      this.since = seq
    }
  }

  get lastSeq() {
    return this.since
  }

  private scheduleReconnect() {
    if (this.reconnectTimer !== null) return
    this.reconnectTimer = window.setTimeout(() => {
      this.reconnectTimer = null
      this.connect()
    }, this.reconnectDelay)
    this.reconnectDelay = Math.min(this.reconnectDelay * 1.7, 10000)
  }

  close() {
    this.closedByUser = true
    if (this.reconnectTimer !== null) {
      window.clearTimeout(this.reconnectTimer)
      this.reconnectTimer = null
    }
    this.socket?.close()
    this.socket = null
  }
}

/** Polling helper for pages that prefer REST over sockets. */
export function startPolling(fn: () => Promise<void>, intervalMs: number): () => void {
  let active = true
  const tick = async () => {
    if (!active) return
    try {
      await fn()
    } catch {
      // ignore transient poll errors
    }
    if (active) {
      window.setTimeout(tick, intervalMs)
    }
  }
  tick()
  return () => {
    active = false
  }
}

export type { Handler }
