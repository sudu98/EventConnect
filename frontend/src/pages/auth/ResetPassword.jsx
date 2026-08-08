import { useState } from 'react'
import { Link, useNavigate, useSearchParams } from 'react-router-dom'
import { AlertCircle } from 'lucide-react'
import AuthShell from './AuthShell'
import Button from '@/components/ui/Button'
import { Input } from '@/components/ui/Field'
import { authApi } from '@/api'
import { useToast } from '@/hooks/useToast'
import { PASSWORD_RULE } from '@/lib/constants'

export default function ResetPassword() {
  const [params] = useSearchParams()
  const token = params.get('token')
  const navigate = useNavigate()
  const toast = useToast()

  const [form, setForm] = useState({ newPassword: '', confirm: '' })
  const [error, setError] = useState(null)
  const [submitting, setSubmitting] = useState(false)

  const set = (key) => (e) => setForm((f) => ({ ...f, [key]: e.target.value }))

  const mismatch = form.confirm.length > 0 && form.newPassword !== form.confirm

  const onSubmit = async (e) => {
    e.preventDefault()
    if (mismatch) return
    setSubmitting(true)
    setError(null)
    try {
      await authApi.resetPassword(token, form.newPassword)
      toast.success('Password updated — sign in with your new password.')
      navigate('/login', { replace: true })
    } catch (err) {
      setError(err.message)
    } finally {
      setSubmitting(false)
    }
  }

  // Someone opened /reset-password directly, or the link lost its query string.
  if (!token) {
    return (
      <AuthShell
        title="Link not valid"
        subtitle="This reset link is missing its token."
        footer={
          <Link to="/login" className="text-brand-600 hover:text-brand-700 font-medium">
            Back to sign in
          </Link>
        }
      >
        <div className="flex gap-2.5 rounded-lg bg-red-50 p-3 ring-1 ring-red-100" role="alert">
          <AlertCircle className="mt-0.5 size-4.5 shrink-0 text-red-500" aria-hidden="true" />
          <p className="text-sm text-red-700">
            Open the link straight from your email, or request a new one.
          </p>
        </div>

        <Button to="/forgot-password" className="mt-4 w-full">
          Request a new link
        </Button>
      </AuthShell>
    )
  }

  return (
    <AuthShell
      title="Set a new password"
      subtitle="Choose something you haven't used before."
      footer={
        <Link to="/login" className="text-brand-600 hover:text-brand-700 font-medium">
          Back to sign in
        </Link>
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
          label="New password"
          type="password"
          value={form.newPassword}
          onChange={set('newPassword')}
          placeholder="••••••••"
          autoComplete="new-password"
          hint={PASSWORD_RULE}
          required
        />
        <Input
          label="Confirm new password"
          type="password"
          value={form.confirm}
          onChange={set('confirm')}
          placeholder="••••••••"
          autoComplete="new-password"
          error={mismatch ? 'Passwords do not match' : undefined}
          required
        />

        <Button type="submit" className="w-full" size="lg" loading={submitting} disabled={mismatch}>
          Update password
        </Button>
      </form>
    </AuthShell>
  )
}
