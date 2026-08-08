import { useState } from 'react'
import { Navigate } from 'react-router-dom'
import { Mail, Pencil, UserCircle } from 'lucide-react'
import Button from '@/components/ui/Button'
import Card, { CardBody, CardHeader } from '@/components/ui/Card'
import { Input, Select } from '@/components/ui/Field'
import { LoadingState } from '@/components/ui/States'
import { attendeeApi } from '@/api'
import { useAuth } from '@/hooks/useAuth'
import { useToast } from '@/hooks/useToast'
import { GENDERS, ROLES } from '@/lib/constants'
import { formatDate, initials, titleCase } from '@/lib/format'

export default function Profile() {
  const { session, role, profile, profileLoading, setProfile } = useAuth()
  const toast = useToast()
  const [editing, setEditing] = useState(false)
  const [saving, setSaving] = useState(false)
  const [form, setForm] = useState(null)

  // Admins have no profile row; organizers manage theirs in the dashboard.
  if (role === ROLES.ADMIN) return <AdminProfile session={session} />
  if (role === ROLES.ORGANIZER) return <Navigate to="/organizer/profile" replace />
  if (profileLoading) return <LoadingState label="Loading your profile…" />
  if (!profile) return <Navigate to="/my/profile/setup" replace />

  const startEdit = () => {
    setForm({
      gender: profile.gender ?? '',
      currentAddress: profile.currentAddress ?? '',
      emergencyContactName: profile.emergencyContactName ?? '',
      emergencyContactPhone: profile.emergencyContactPhone ?? '',
    })
    setEditing(true)
  }

  const set = (key) => (e) => setForm((f) => ({ ...f, [key]: e.target.value }))

  const save = async (e) => {
    e.preventDefault()
    setSaving(true)
    try {
      const updated = await attendeeApi.update(profile.attendeeProfileId, form)
      setProfile(updated)
      setEditing(false)
      toast.success('Profile updated.')
    } catch (err) {
      toast.error(err.message)
    } finally {
      setSaving(false)
    }
  }

  return (
    <div className="mx-auto max-w-3xl px-4 py-8 sm:px-6">
      <h1 className="text-2xl font-bold tracking-tight text-slate-900">My profile</h1>
      <p className="mt-1 text-sm text-slate-500">Your account and attendee details.</p>

      <Card className="mt-6">
        <CardBody className="flex flex-wrap items-center gap-4">
          <span className="bg-brand-100 text-brand-700 grid size-16 shrink-0 place-items-center overflow-hidden rounded-full text-lg font-semibold">
            {profile.profileImageUrl ? (
              <img src={profile.profileImageUrl} alt="" className="size-full object-cover" />
            ) : (
              initials(profile.firstName, profile.lastName)
            )}
          </span>
          <div className="min-w-0 flex-1">
            <h2 className="truncate text-lg font-semibold text-slate-900">
              {profile.firstName} {profile.lastName}
            </h2>
            <p className="flex items-center gap-1.5 text-sm text-slate-500">
              <Mail className="size-3.5" aria-hidden="true" />
              {profile.email ?? session.email}
            </p>
            <p className="mt-0.5 text-xs text-slate-400">
              Attendee since {formatDate(profile.createdAt)}
            </p>
          </div>
          {!editing && (
            <Button variant="secondary" size="sm" onClick={startEdit}>
              <Pencil className="size-3.5" aria-hidden="true" />
              Edit
            </Button>
          )}
        </CardBody>
      </Card>

      <Card className="mt-5">
        <CardHeader title="Attendee details" />
        <CardBody>
          {editing ? (
            <form onSubmit={save} className="space-y-4">
              <Select
                label="Gender"
                placeholder="Select gender"
                value={form.gender}
                onChange={set('gender')}
                options={GENDERS.map((g) => ({ value: g, label: titleCase(g) }))}
              />
              <Input
                label="Current address"
                value={form.currentAddress}
                onChange={set('currentAddress')}
                maxLength={255}
              />
              <Input
                label="Emergency contact name"
                value={form.emergencyContactName}
                onChange={set('emergencyContactName')}
                maxLength={70}
              />
              <Input
                label="Emergency contact phone"
                value={form.emergencyContactPhone}
                onChange={set('emergencyContactPhone')}
                hint="A Nepali mobile number starting 96–99."
              />
              <div className="flex gap-2">
                <Button type="submit" loading={saving}>
                  Save changes
                </Button>
                <Button variant="secondary" onClick={() => setEditing(false)} disabled={saving}>
                  Cancel
                </Button>
              </div>
            </form>
          ) : (
            <dl className="grid gap-4 sm:grid-cols-2">
              <Detail label="Gender">{titleCase(profile.gender) || '—'}</Detail>
              <Detail label="Current address">{profile.currentAddress || '—'}</Detail>
              <Detail label="Emergency contact">{profile.emergencyContactName || '—'}</Detail>
              <Detail label="Emergency phone">{profile.emergencyContactPhone || '—'}</Detail>
            </dl>
          )}
        </CardBody>
      </Card>
    </div>
  )
}

function AdminProfile({ session }) {
  return (
    <div className="mx-auto max-w-3xl px-4 py-8 sm:px-6">
      <h1 className="text-2xl font-bold tracking-tight text-slate-900">My profile</h1>
      <Card className="mt-6">
        <CardBody className="flex items-center gap-4">
          <span className="bg-brand-100 grid size-14 place-items-center rounded-full">
            <UserCircle className="text-brand-700 size-7" aria-hidden="true" />
          </span>
          <div>
            <h2 className="font-semibold text-slate-900">{session.email}</h2>
            <p className="text-sm text-slate-500">Administrator</p>
          </div>
          <Button to="/admin" variant="secondary" size="sm" className="ml-auto">
            Go to console
          </Button>
        </CardBody>
      </Card>
    </div>
  )
}

function Detail({ label, children }) {
  return (
    <div>
      <dt className="text-xs font-medium tracking-wide text-slate-400 uppercase">{label}</dt>
      <dd className="mt-0.5 text-sm font-medium text-slate-800">{children}</dd>
    </div>
  )
}
