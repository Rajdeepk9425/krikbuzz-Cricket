import { NavLink, Outlet, useNavigate } from 'react-router-dom'
import { Home, Trophy, MessageSquare, Crown, Clapperboard, LogOut, LayoutDashboard, User as UserIcon } from 'lucide-react'
import { useAuth } from '../store/auth'

const navItems = [
  { to: '/', label: 'Home', icon: Home, end: true },
  { to: '/matches', label: 'Matches', icon: Clapperboard, end: false },
  { to: '/leaderboard/demo', label: 'Rankings', icon: Trophy, end: false },
]

const mobileNav = [
  { to: '/', label: 'Home', icon: Home, end: true },
  { to: '/matches', label: 'Matches', icon: Clapperboard, end: false },
  { to: '/predict/demo', label: 'Predict', icon: MessageSquare, end: false },
  { to: '/leaderboard/demo', label: 'Board', icon: Trophy, end: false },
  { to: '/profile', label: 'Profile', icon: UserIcon, end: false },
]

export default function Layout() {
  const { user, logout } = useAuth()
  const navigate = useNavigate()

  const handleLogout = () => {
    logout()
    navigate('/login')
  }

  return (
    <div className="min-h-screen flex flex-col">
      <header className="sticky top-0 z-30 bg-ink-950/90 backdrop-blur border-b border-white/10">
        <div className="mx-auto max-w-6xl px-4 h-14 flex items-center gap-4">
          <NavLink to="/" className="flex items-center gap-2 shrink-0">
            <span className="grid place-items-center w-9 h-9 rounded-xl bg-pitch-500 text-ink-950 font-black text-lg">K</span>
            <span className="font-extrabold text-lg tracking-tight">
              Krikbuzz<span className="text-pitch-400"> Live</span>
            </span>
          </NavLink>

          <nav className="hidden md:flex items-center gap-1 ml-4">
            {navItems.map((item) => (
              <NavLink
                key={item.to}
                to={item.to}
                end={item.end}
                className={({ isActive }) =>
                  `px-3 py-2 rounded-lg text-sm font-semibold transition-colors ${
                    isActive ? 'bg-white/10 text-pitch-400' : 'text-slate-300 hover:text-white'
                  }`
                }
              >
                {item.label}
              </NavLink>
            ))}
            {user?.role === 'ADMIN' && (
              <NavLink
                to="/admin"
                className={({ isActive }) =>
                  `px-3 py-2 rounded-lg text-sm font-semibold transition-colors flex items-center gap-1.5 ${
                    isActive ? 'bg-white/10 text-pitch-400' : 'text-slate-300 hover:text-white'
                  }`
                }
              >
                <LayoutDashboard size={15} /> Admin
              </NavLink>
            )}
          </nav>

          <div className="ml-auto flex items-center gap-3">
            {user ? (
              <>
                <div className="hidden sm:flex items-center gap-2 text-sm">
                  <span className="grid place-items-center w-8 h-8 rounded-full bg-pitch-500/20 text-pitch-400 font-bold text-sm">
                    {user.name.charAt(0).toUpperCase()}
                  </span>
                  <span className="text-slate-300">{user.name}</span>
                </div>
                <button onClick={handleLogout} className="btn-ghost !py-1.5 !px-3 text-xs" title="Logout">
                  <LogOut size={14} /> <span className="hidden sm:inline">Logout</span>
                </button>
              </>
            ) : (
              <NavLink to="/login" className="btn-primary !py-1.5 !px-4 text-xs">
                Sign In
              </NavLink>
            )}
          </div>
        </div>
      </header>

      <main className="mx-auto w-full max-w-6xl flex-1 px-4 py-4 pb-24 md:pb-8">
        <Outlet />
      </main>

      <nav className="md:hidden fixed bottom-0 inset-x-0 z-30 bg-ink-950/95 backdrop-blur border-t border-white/10">
        <div className="mx-auto max-w-6xl grid grid-cols-5 px-1">
          {mobileNav.map((item) => (
            <NavLink
              key={item.to}
              to={item.to}
              end={item.end}
              className={({ isActive }) =>
                `flex flex-col items-center gap-0.5 py-2.5 text-[10px] font-semibold ${
                  isActive ? 'text-pitch-400' : 'text-slate-500'
                }`
              }
            >
              <item.icon size={20} />
              {item.label}
            </NavLink>
          ))}
        </div>
      </nav>
    </div>
  )
}

export { Crown }
