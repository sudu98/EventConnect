import { useState } from 'react'
import { Link } from 'react-router-dom'
import { AlertCircle, MailCheck } from 'lucide-react'
import AuthShell from './AuthShell'
import Button from '@/components/ui/Button'
import { Input } from '@/components/ui/Field'
import { authApi } from '@/api'

export default function ForgotPassword() {
  const [email, setEmail] = useState('')
  const [sent, setSent] = useState(false)
  const [error, setError] = useState(null)
  const [submitting, setSubmitting] = useState(false)

  const onSubmit = async (e) => {
    e.preventDefault()
    setSubmitting(true)
    setError(null)
    try {
      await authApi.forgotPassword(email)
      setSent(true)
    } catch (err) {
      setError(err.message)
    } finally {
      setSubmitting(false)
    }
  }

  // The backend never reveals whether the address is registered, so the
  // confirmation screen is intentionally vague about what happened.
  if (sent) {
    return (
      <AuthShell
        title="Check your inbox"
        subtitle="If an account exists for that email, a reset link is on its way."
        footer={
          <Link to="/login" className="text-brand-600 hover:text-brand-700 font-medium">
            Back to sign in
          </Link>
        }
      >
        <div className="flex gap-3 rounded-lg bg-emerald-50 p-4 ring-1 ring-emerald-100">
          <MailCheck className="mt-0.5 size-5 shrink-0 text-emerald-600" aria-hidden="true" />
          <div className="text-sm text-emerald-800">
            <p className="font-medium">Sent to {email}</p>
            <p className="mt-1 text-emerald-700">
              The link expires in 15 minutes and can be used once. Nothing arrived? Check your spam
              folder, then try again.
            </p>
          </div>
        </div>

        <Button variant="secondary" className="mt-4 w-full" onClick={() => setSent(false)}>
          Use a different email
        </Button>
      </AuthShell>
    )
  }

  return (
    <AuthShell
      title="Forgot your password?"
      subtitle="Enter your email and we'll send you a link to set a new one."
      footer={
        <>
          Remembered it?{' '}
          <Link to="/login" className="text-brand-600 hover:text-brand-700 font-medium">
            Back to sign in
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
          value={email}
          onChange={(e) => setEmail(e.target.value)}
          placeholder="you@example.com"
          autoComplete="email"
          required
        />

        <Button type="submit" className="w-full" size="lg" loading={submitting}>
          Send reset link
        </Button>
      </form>
    </AuthShell>
  )
}
