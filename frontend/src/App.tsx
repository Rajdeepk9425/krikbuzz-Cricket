import { useEffect } from 'react'
import { Navigate, Route, Routes } from 'react-router-dom'
import Layout from './components/Layout'
import { useAuth } from './store/auth'
import Login from './pages/Login'
import Home from './pages/Home'
import Matches from './pages/Matches'
import MatchCentre from './pages/MatchCentre'
import Predict from './pages/Predict'
import Leaderboard from './pages/Leaderboard'
import Chat from './pages/Chat'
import AskAi from './pages/AskAi'
import Admin from './pages/Admin'
import Profile from './pages/Profile'
import NotFound from './pages/NotFound'

function RequireAuth({ children }: { children: React.ReactNode }) {
  const { token, initialized } = useAuth()
  if (!initialized) return null
  if (!token) return <Navigate to="/login" replace />
  return <>{children}</>
}

export default function App() {
  const hydrate = useAuth((s) => s.hydrate)

  useEffect(() => {
    hydrate()
  }, [hydrate])

  return (
    <Routes>
      <Route path="/login" element={<Login />} />
      <Route
        element={
          <RequireAuth>
            <Layout />
          </RequireAuth>
        }
      >
        <Route path="/" element={<Home />} />
        <Route path="/matches" element={<Matches />} />
        <Route path="/match/:id" element={<MatchCentre />} />
        <Route path="/predict/:id" element={<Predict />} />
        <Route path="/leaderboard/:id" element={<Leaderboard />} />
        <Route path="/chat/:id" element={<Chat />} />
        <Route path="/ask/:id" element={<AskAi />} />
        <Route path="/admin" element={<Admin />} />
        <Route path="/profile" element={<Profile />} />
        <Route path="*" element={<NotFound />} />
      </Route>
    </Routes>
  )
}
