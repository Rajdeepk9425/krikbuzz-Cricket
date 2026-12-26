export interface UserSummary {
  id: string
  name: string
  email: string
  role: 'FAN' | 'ADMIN'
}

export interface AuthResponse {
  token: string
  user: UserSummary
}

export interface Score {
  team: string
  runs: number
  wickets: number
  overs: string
  runRate: number
}

export interface MatchSummary {
  id: string
  title: string
  status: 'LIVE' | 'UPCOMING' | 'COMPLETED'
  format: string
  venue?: string | null
  battingTeam?: string | null
  bowlingTeam?: string | null
  currentInnings: number
  targetRuns?: number | null
  score?: Score | null
}

export interface InningsView {
  innings: number
  battingTeam: string
  bowlingTeam: string
  runs: number
  wickets: number
  overs: string
  legalBalls: number
  runRate: number
  targetRuns?: number | null
  status: string
  requiredRuns?: number
}

export interface Scoreboard {
  matchId: string
  title: string
  status: string
  format: string
  venue?: string | null
  battingTeam?: string | null
  bowlingTeam?: string | null
  targetRuns?: number | null
  innings: InningsView[]
  batter?: string
  bowler?: string
  lastSeq?: number
  totalBalls?: number
}

export interface BallEvent {
  type: 'ball'
  matchId: string
  seq: number
  innings: number
  over: number
  ballInOver: number
  batter: string
  bowler: string
  runs: number
  extras: number
  extraType: 'NONE' | 'WIDE' | 'NO_BALL' | 'BYE' | 'LEG_BYE'
  wicket: boolean
  legal: boolean
  commentary?: string | null
  occurredAt: string
}

export interface CommentaryEvent {
  type: 'commentary'
  matchId: string
  seq: number
  content: string
  provider: string
}

export interface ChatMessageView {
  id: string
  matchId: string
  userId: string
  userName: string
  text: string
  moderationStatus: string
  createdAt: string
}

export interface PredictionView {
  id: string
  innings: number
  over: number
  bucket: string
  points: number
  status: 'PENDING' | 'LOCKED' | 'SCORED'
  createdAt: string
  scoredAt?: string | null
}

export interface LeaderboardRow {
  rank: number
  userId: string
  userName: string
  totalPoints: number
  correctCount: number
  predictionCount: number
  accuracy: number
}

export interface PredictionState {
  currentOver: number
  nextOver: number
  locksInSeconds: number
  open: boolean
  myPoints: number
  myRank: number | null
  myUserName: string
}

export interface SimulatorStatus {
  matchId: string
  running: boolean
  enabled: boolean
  intervalMs: number
  lastBallAt?: string | null
}

export interface AskResult {
  answer: string
  provider: string
  model: string
  grounded: boolean
}

export interface AdminStats {
  totals: {
    registeredUsers: number
    matches: number
    balls: number
    predictions: number
    chatMessages: number
    leaderboardEntries: number
  }
  realtime: { websocketConnections: number }
  simulator: SimulatorStatus
  health: { database: string; websocket: string; aiProvider: string; aiRemoteEnabled: boolean }
}
