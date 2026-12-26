import { create } from 'zustand'
import type { UserSummary } from '../types'
import { authApi } from '../api/client'

interface AuthState {
  user: UserSummary | null
  token: string | null
  initialized: boolean
  signup: (name: string, email: string, password: string) => Promise<void>
  login: (email: string, password: string) => Promise<void>
  logout: () => void
  hydrate: () => Promise<void>
}

function loadUser(): UserSummary | null {
  const raw = localStorage.getItem('krikbuzz.user')
  return raw ? (JSON.parse(raw) as UserSummary) : null
}

export const useAuth = create<AuthState>((set) => ({
  user: loadUser(),
  token: localStorage.getItem('krikbuzz.token'),
  initialized: false,

  async signup(name, email, password) {
    const response = await authApi.signup({ name, email, password })
    localStorage.setItem('krikbuzz.token', response.token)
    localStorage.setItem('krikbuzz.user', JSON.stringify(response.user))
    set({ user: response.user, token: response.token })
  },

  async login(email, password) {
    const response = await authApi.login({ email, password })
    localStorage.setItem('krikbuzz.token', response.token)
    localStorage.setItem('krikbuzz.user', JSON.stringify(response.user))
    set({ user: response.user, token: response.token })
  },

  logout() {
    localStorage.removeItem('krikbuzz.token')
    localStorage.removeItem('krikbuzz.user')
    set({ user: null, token: null })
  },

  async hydrate() {
    const token = localStorage.getItem('krikbuzz.token')
    if (!token) {
      set({ initialized: true })
      return
    }
    try {
      const user = await authApi.me()
      localStorage.setItem('krikbuzz.user', JSON.stringify(user))
      set({ user, token, initialized: true })
    } catch {
      localStorage.removeItem('krikbuzz.token')
      localStorage.removeItem('krikbuzz.user')
      set({ user: null, token: null, initialized: true })
    }
  },
}))
