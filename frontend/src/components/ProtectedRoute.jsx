import { Navigate, Outlet, useLocation } from 'react-router-dom'
import { useAuth } from '@/hooks/useAuth'
import { homeFor } from '@/lib/routes'

/**
 * Gates a branch of the route tree. Signed-out visitors are sent to /login with
 * the attempted path so they land back here after signing in; signed-in users
 * with the wrong role get their own home instead of a dead end.
 */
export default function ProtectedRoute({ roles }) {
  const { isAuthenticated, role } = useAuth()
  const location = useLocation()

  if (!isAuthenticated) {
    return <Navigate to="/login" state={{ from: location }} replace />
  }

  if (roles && !roles.includes(role)) {
    return <Navigate to={homeFor(role)} replace />
  }

  return <Outlet />
}
