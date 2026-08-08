import { useState } from 'react'
import { Link, Navigate, useLocation, useNavigate } from 'react-router-dom'
import { AlertCircle } from 'lucide-react'
import AuthShell from './AuthShell'
import Button from '@/components/ui/Button'
import { Input } from '@/components/ui/Field'
import { homeFor } from '@/lib/routes'
import { useAuth } from '@/hooks/useAuth'
import { useToast } from '@/hooks/useToast'

export default function Login() {
  const { login, isAuthenticated, role } = useAuth()
  const navigate = useNavigate()
  const location = useLocation()
  const toast = useToast()

  const [form, setForm] = useState({ email: '', password: '' })
  const [error, setError] = useState(null)
  const [submitting, setSubmitting] = useState(false)

  // Set by ProtectedRoute when it bounced someone here from a guarded page.
  const from = location.state?.from?.pathname

  // This fires on the re-render that follows a successful sign-in, so it must
  // honour `from` too — otherwise it races the navigate() below and wins,
  // dropping the user on their role's home instead of the page they wanted.
  if (isAuthenticated) return <Navigate to={from ?? homeFor(role)} replace />

  const set = (key) => (e) => setForm((f) => ({ ...f, [key]: e.target.value }))

  const onSubmit = async (e) => {
    e.preventDefault()
    setSubmitting(true)
    setError(null)
    try {
      const session = await login(form)
      toast.success('Welcome back!')
      navigate(from ?? homeFor(session.role), { replace: true })
    } catch (err) {
      setError(err.message)
    } finally {
      setSubmitting(false)
    }
  }

  return (
    <AuthShell
      title="Sign in"
      subtitle="Welcome back — pick up where you left off."
      footer={
        <>
          New to EventConnect?{' '}
          <Link to="/register" className="text-brand-600 hover:text-brand-700 font-medium">
            Create an account
          </Link>
        </>
      }
    >
      <form onSubmit={onSubmit} className="space-y-4">
        {error && (
          <div className="flex gap-2.5 rounded-lg bg-red-50 p-3 ring-1 ring-red-100" role="alert">
            <AlertCircle className="mt-0.5 size-4.5 shrink-0 text-red-500" aria-hidden="true" />
            <p className="text-sm text-red-700">{error}</p>
          </div>
        )}

        <Input
          label="Email"
          type="email"
          value={form.email}
          onChange={set('email')}
          placeholder="you@example.com"
          autoComplete="email"
          required
        />
        <Input
          label="Password"
          type="password"
          value={form.password}
          onChange={set('password')}
          placeholder="••••••••"
          autoComplete="current-password"
          required
        />

        <div className="text-right">
          <Link
            to="/forgot-password"
            className="text-brand-600 hover:text-brand-700 text-sm font-medium"
          >
            Forgot password?
          </Link>
        </div>

        <Button type="submit" className="w-full" size="lg" loading={submitting}>
          Sign in
        </Button>
      </form>
    </AuthShell>
  )
}
