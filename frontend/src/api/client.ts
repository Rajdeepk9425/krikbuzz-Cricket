import axios from 'axios'
import type {
  AdminStats,
  AuthResponse,
  BallEvent,
  ChatMessageView,
  LeaderboardRow,
  MatchSummary,
  PredictionState,
  PredictionView,
  Scoreboard,
  SimulatorStatus,
  AskResult,
  UserSummary,
} from '../types'

export const api = axios.create({
  baseURL: import.meta.env.VITE_API_URL ?? '/api',
  timeout: 15000,
})

api.interceptors.request.use((config) => {
  const token = localStorage.getItem('krikbuzz.token')
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

api.interceptors.response.use(
  (response) => response,
  (error) => {
    const status = error?.response?.status
    if (status === 401 && !window.location.pathname.startsWith('/login')) {
      localStorage.removeItem('krikbuzz.token')
      localStorage.removeItem('krikbuzz.user')
      if (!window.location.pathname.startsWith('/login')) {
        window.location.href = '/login'
      }
    }
    return Promise.reject(error)
  },
)

function unwrap<T>(promise: Promise<{ data: T }>): Promise<T> {
  return promise.then((r) => r.data)
}

export const authApi = {
  signup: (payload: { name: string; email: string; password: string }) =>
    unwrap(api.post<AuthResponse>('/auth/signup', payload)),
  login: (payload: { email: string; password: string }) =>
    unwrap(api.post<AuthResponse>('/auth/login', payload)),
  me: () => unwrap(api.get<UserSummary>('/auth/me')),
}

export const matchApi = {
  list: () => unwrap(api.get<MatchSummary[]>('/matches')),
  get: (id: string) =>
    unwrap(api.get<{ match: MatchSummary; scoreboard: Scoreboard }>(`/matches/${id}`)),
  create: (payload: {
    title: string
    battingTeam: string
    bowlingTeam: string
    venue?: string
    format: string
    targetRuns?: number
  }) => unwrap(api.post<MatchSummary>('/matches', payload)),
}

export const ballApi = {
  list: (matchId: string, since = 0) =>
    unwrap(api.get<{ balls: BallEvent[] }>(`/matches/${matchId}/balls`, { params: { since } })),
}

export const predictionApi = {
  submit: (matchId: string, payload: { innings: number; over: number; bucket: string }) =>
    unwrap(api.post<PredictionView>(`/matches/${matchId}/predictions`, payload)),
  my: (matchId: string) =>
    unwrap(
      api.get<{ predictions: PredictionView[]; state: PredictionState }>(`/matches/${matchId}/predictions`),
    ),
  state: (matchId: string) => unwrap(api.get<PredictionState>(`/matches/${matchId}/predictions/state`)),
  leaderboard: (matchId: string) =>
    unwrap(api.get<{ leaderboard: LeaderboardRow[] }>(`/matches/${matchId}/leaderboard`)),
}

export const chatApi = {
  messages: (matchId: string, limit = 50) =>
    unwrap(
      api.get<{ messages: ChatMessageView[]; rateLimit: { maxMessages: number; windowSeconds: number } }>(
        `/matches/${matchId}/chat`,
        { params: { limit } },
      ),
    ),
  send: (matchId: string, text: string) =>
    unwrap(api.post<ChatMessageView>(`/matches/${matchId}/chat`, { text })),
}

export const askApi = {
  ask: (matchId: string, question: string) =>
    unwrap(api.post<AskResult>(`/matches/${matchId}/ask`, { question })),
}

export const simulatorApi = {
  status: (matchId: string) => unwrap(api.get<SimulatorStatus>(`/matches/${matchId}/simulator/status`)),
  control: (matchId: string, action: 'start' | 'stop') =>
    unwrap(api.post<SimulatorStatus>(`/matches/${matchId}/simulate`, { action })),
}

export const adminApi = {
  stats: () => unwrap(api.get<AdminStats>('/admin/stats')),
}
