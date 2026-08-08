import { useState } from 'react'
import { Navigate, useLocation, useNavigate } from 'react-router-dom'
import { AlertCircle, UserCircle } from 'lucide-react'
import Button from '@/components/ui/Button'
import Card, { CardBody, CardHeader } from '@/components/ui/Card'
import { FileInput, Input, Select } from '@/components/ui/Field'
import { attendeeApi } from '@/api'
import { useAuth } from '@/hooks/useAuth'
import { useToast } from '@/hooks/useToast'
import { GENDERS } from '@/lib/constants'

export default function ProfileSetup() {
  const { session, profile, profileLoading, setProfile } = useAuth()
  const navigate = useNavigate()
  const location = useLocation()
  const toast = useToast()

  const [form, setForm] = useState({
    gender: '',
    currentAddress: '',
    emergencyContactName: '',
    emergencyContactPhone: '',
  })
  const [image, setImage] = useState(null)
  const [error, setError] = useState(null)
  const [submitting, setSubmitting] = useState(false)

  // Already onboarded — nothing to do here.
  if (!profileLoading && profile) return <Navigate to="/my/profile" replace />

  const set = (key) => (e) => setForm((f) => ({ ...f, [key]: e.target.value }))

  const onSubmit = async (e) => {
    e.preventDefault()
    if (!image) {
      setError('A profile photo is required by the server.')
      return
    }

    setSubmitting(true)
    setError(null)
    try {
      const created = await attendeeApi.create({ userId: session.userId, ...form }, image)
      setProfile(created)
      toast.success('Profile created — you can book tickets now.')
      navigate(location.state?.redirectTo ?? '/my/bookings', { replace: true })
    } catch (err) {
      setError(err.message)
    } finally {
      setSubmitting(false)
    }
  }

  return (
    <div className="mx-auto max-w-xl px-4 py-10 sm:px-6">
      <div className="mb-6 text-center">
        <span className="bg-brand-50 mx-auto grid size-12 place-items-center rounded-xl">
          <UserCircle className="text-brand-600 size-6" aria-hidden="true" />
        </span>
        <h1 className="mt-4 text-2xl font-bold tracking-tight text-slate-900">
          Complete your profile
        </h1>
        <p className="mt-1.5 text-sm text-slate-500">
          We need a few details before you can book your first ticket.
        </p>
      </div>

      <Card>
        <CardHeader title="Attendee details" description="All fields are required." />
        <CardBody>
          <form onSubmit={onSubmit} className="space-y-4">
            {error && (
              <div
                className="flex gap-2.5 rounded-lg bg-red-50 p-3 ring-1 ring-red-100"
                role="alert"
              >
                <AlertCircle className="mt-0.5 size-4.5 shrink-0 text-red-500" aria-hidden="true" />
                <p className="text-sm text-red-700">{error}</p>
              </div>
            )}

            <Select
              label="Gender"
              placeholder="Select gender"
              value={form.gender}
              onChange={set('gender')}
              options={GENDERS.map((g) => ({ value: g, label: g.charAt(0) + g.slice(1).toLowerCase() }))}
              required
            />
            <Input
              label="Current address"
              value={form.currentAddress}
              onChange={set('currentAddress')}
              placeholder="Balkumari, Lalitpur"
              maxLength={255}
              required
            />
            <Input
              label="Emergency contact name"
              value={form.emergencyContactName}
              onChange={set('emergencyContactName')}
              placeholder="Jane Doe"
              maxLength={70}
              required
            />
            <Input
              label="Emergency contact phone"
              value={form.emergencyContactPhone}
              onChange={set('emergencyContactPhone')}
              placeholder="9812345678"
              hint="A Nepali mobile number starting 96–99."
              required
            />
            <FileInput
              label="Profile photo"
              onFile={setImage}
              hint={image ? image.name : 'JPG or PNG, required by the server.'}
              required
            />

            <Button type="submit" className="w-full" size="lg" loading={submitting}>
              Save and continue
            </Button>
          </form>
        </CardBody>
      </Card>
    </div>
  )
}
