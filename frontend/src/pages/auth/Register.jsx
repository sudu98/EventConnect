import { useState } from 'react'
import { Link, Navigate, useNavigate } from 'react-router-dom'
import { AlertCircle, Building2, User } from 'lucide-react'
import AuthShell from './AuthShell'
import Button from '@/components/ui/Button'
import { Input } from '@/components/ui/Field'
import { homeFor } from '@/lib/routes'
import { useAuth } from '@/hooks/useAuth'
import { useToast } from '@/hooks/useToast'
import { PASSWORD_RULE } from '@/lib/constants'

const ACCOUNT_TYPES = [
  {
    value: 'ATTENDEE',
    icon: User,
    title: 'Attendee',
    body: 'Discover events and book tickets',
  },
  {
    value: 'ORGANIZER',
    icon: Building2,
    title: 'Organizer',
    body: 'Publish events and sell tickets',
  },
]

// Mirrors the backend @Pattern on RegisterRequest.password so the user gets
// told before a round trip.
const PASSWORD_PATTERN = /^(?=.*[a-z])(?=.*[A-Z])(?=.*\d)(?=.*[@#$%^&+=!]).{8,20}$/

export default function Register() {
  const { register, login, isAuthenticated, role } = useAuth()
  const navigate = useNavigate()
  const toast = useToast()

  const [form, setForm] = useState({
    firstName: '',
    lastName: '',
    email: '',
    password: '',
    roleRequest: 'ATTENDEE',
  })
  const [error, setError] = useState(null)
  const [fieldError, setFieldError] = useState(null)
  const [submitting, setSubmitting] = useState(false)

  if (isAuthenticated) return <Navigate to={homeFor(role)} replace />

  const set = (key) => (e) => setForm((f) => ({ ...f, [key]: e.target.value }))

  const onSubmit = async (e) => {
    e.preventDefault()
    setError(null)
    setFieldError(null)

    if (!PASSWORD_PATTERN.test(form.password)) {
      setFieldError(PASSWORD_RULE)
      return
    }

    setSubmitting(true)
    try {
      await register(form)
      // Registration does not return a token, so sign in straight away to give
      // the user a session instead of bouncing them to the login screen.
      const session = await login({ email: form.email, password: form.password })
      toast.success('Account created. Welcome to EventConnect!')
      navigate(
        session.role === 'ATTENDEE' ? '/my/profile/setup' : '/organizer/profile',
        { replace: true },
      )
    } catch (err) {
      setError(err.message)
    } finally {
      setSubmitting(false)
    }
  }

  return (
    <AuthShell
      title="Create your account"
      subtitle="Join EventConnect in under a minute."
      footer={
        <>
          Already have an account?{' '}
          <Link to="/login" className="text-brand-600 hover:text-brand-700 font-medium">
            Sign in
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

        <fieldset>
          <legend className="mb-2 block text-sm font-medium text-slate-700">I am joining as</legend>
          <div className="grid grid-cols-2 gap-2.5">
            {ACCOUNT_TYPES.map(({ value, icon: Icon, title, body }) => {
              const active = form.roleRequest === value
              return (
                <button
                  key={value}
                  type="button"
                  onClick={() => setForm((f) => ({ ...f, roleRequest: value }))}
                  aria-pressed={active}
                  className={`rounded-lg border p-3 text-left transition ${
                    active
                      ? 'border-brand-500 bg-brand-50 ring-brand-200 ring-2'
                      : 'border-slate-300 hover:border-slate-400'
                  }`}
                >
                  <Icon
                    className={`size-4.5 ${active ? 'text-brand-600' : 'text-slate-400'}`}
                    aria-hidden="true"
                  />
                  <p className="mt-1.5 text-sm font-medium text-slate-900">{title}</p>
                  <p className="mt-0.5 text-xs text-slate-500">{body}</p>
                </button>
              )
            })}
          </div>
        </fieldset>

        <div className="grid grid-cols-2 gap-3">
          <Input
            label="First name"
            value={form.firstName}
            onChange={set('firstName')}
            placeholder="Sudeep"
            autoComplete="given-name"
            required
          />
          <Input
            label="Last name"
            value={form.lastName}
            onChange={set('lastName')}
            placeholder="Rijal"
            autoComplete="family-name"
            required
          />
        </div>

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
          autoComplete="new-password"
          hint={PASSWORD_RULE}
          error={fieldError}
          required
        />

        <Button type="submit" className="w-full" size="lg" loading={submitting}>
          Create account
        </Button>
      </form>
    </AuthShell>
  )
}
