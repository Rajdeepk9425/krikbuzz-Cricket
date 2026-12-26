import { Link } from 'react-router-dom'
import { Home } from 'lucide-react'
import { Card } from '../components/ui'

export default function NotFound() {
  return (
    <div className="min-h-[50vh] grid place-items-center">
      <Card className="text-center max-w-sm">
        <div className="text-6xl font-black text-pitch-500/30 mb-2">404</div>
        <h1 className="text-xl font-extrabold mb-2">Page not found</h1>
        <p className="text-sm text-slate-400 mb-4">
          The page you're looking for has been bowled out.
        </p>
        <Link to="/" className="btn-primary inline-flex">
          <Home size={16} /> Back to Home
        </Link>
      </Card>
    </div>
  )
}
