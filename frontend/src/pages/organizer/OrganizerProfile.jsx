import { useState } from 'react'
import { AlertCircle, Building2, Pencil } from 'lucide-react'
import { PageHeader } from '@/layouts/DashboardLayout'
import Badge from '@/components/ui/Badge'
import Button from '@/components/ui/Button'
import Card, { CardBody, CardHeader } from '@/components/ui/Card'
import { FileInput, Input, Select } from '@/components/ui/Field'
import { LoadingState } from '@/components/ui/States'
import { organizerApi } from '@/api'
import { useAuth } from '@/hooks/useAuth'
import { useToast } from '@/hooks/useToast'
import { ORGANIZER_TYPES } from '@/lib/constants'
import { formatDate, initials, titleCase } from '@/lib/format'

const EMPTY = {
  businessName: '',
  businessEmail: '',
  phoneNum: '',
  organizerType: 'BUSINESS',
  panNumber: '',
  websiteUrl: '',
  address: '',
  city: '',
  country: 'Nepal',
}

export default function OrganizerProfile() {
  const { session, profile, profileLoading, setProfile } = useAuth()
  const toast = useToast()
  const [editing, setEditing] = useState(false)
  const [form, setForm] = useState(EMPTY)
  const [image, setImage] = useState(null)
  const [error, setError] = useState(null)
  const [saving, setSaving] = useState(false)

  if (profileLoading) return <LoadingState label="Loading business profile…" />

  const creating = !profile
  const set = (key) => (e) => setForm((f) => ({ ...f, [key]: e.target.value }))

  const startEdit = () => {
    setForm({
      businessName: profile.businessName ?? '',
      businessEmail: profile.businessEmail ?? '',
      phoneNum: profile.phoneNum ?? '',
      organizerType: profile.organizerType ?? 'BUSINESS',
      panNumber: profile.panNumber ?? '',
      websiteUrl: profile.websiteUrl ?? '',
      address: profile.address ?? '',
      city: profile.city ?? '',
      country: profile.country ?? 'Nepal',
    })
    setEditing(true)
  }

  const save = async (e) => {
    e.preventDefault()
    setError(null)

    if (creating && !image) {
      setError('A business logo or profile photo is required.')
      return
    }

    setSaving(true)
    try {
      const payload = { ...form, panNumber: Number(form.panNumber) }
      const saved = creating
        ? await organizerApi.create(session.userId, payload, image)
        : await organizerApi.update(profile.id, payload)
      setProfile(saved)
      setEditing(false)
      toast.success(creating ? 'Business profile created.' : 'Business profile updated.')
    } catch (err) {
      setError(err.message)
    } finally {
      setSaving(false)
    }
  }

  if (creating || editing) {
    return (
      <>
        <PageHeader
          title={creating ? 'Set up your business profile' : 'Edit business profile'}
          description={
            creating
              ? 'These details appear on your event pages and are used for verification.'
              : 'Update the information attendees and administrators see.'
          }
        />

        <Card>
          <CardHeader title="Business details" />
          <CardBody>
            <form onSubmit={save} className="space-y-4">
              {error && (
                <div
                  className="flex gap-2.5 rounded-lg bg-red-50 p-3 ring-1 ring-red-100"
                  role="alert"
                >
                  <AlertCircle
                    className="mt-0.5 size-4.5 shrink-0 text-red-500"
                    aria-hidden="true"
                  />
                  <p className="text-sm text-red-700">{error}</p>
                </div>
              )}

              <div className="grid gap-4 sm:grid-cols-2">
                <Input
                  label="Business name"
                  value={form.businessName}
                  onChange={set('businessName')}
                  placeholder="Tech Spark Events Pvt. Ltd."
                  required
                />
                <Select
                  label="Business type"
                  value={form.organizerType}
                  onChange={set('organizerType')}
                  options={ORGANIZER_TYPES.map((t) => ({ value: t, label: titleCase(t) }))}
                  required
                />
              </div>

              <div className="grid gap-4 sm:grid-cols-2">
                <Input
                  label="Business email"
                  type="email"
                  value={form.businessEmail}
                  onChange={set('businessEmail')}
                  placeholder="hello@techspark.com.np"
                  required
                />
                <Input
                  label="Phone number"
                  value={form.phoneNum}
                  onChange={set('phoneNum')}
                  placeholder="9812345678"
                  maxLength={10}
                  required
                />
              </div>

              <div className="grid gap-4 sm:grid-cols-2">
                <Input
                  label="PAN number"
                  type="number"
                  value={form.panNumber}
                  onChange={set('panNumber')}
                  placeholder="123456789"
                  hint="Exactly 9 digits."
                  required
                />
                <Input
                  label="Website"
                  value={form.websiteUrl}
                  onChange={set('websiteUrl')}
                  placeholder="https://techspark.com.np"
                  hint="Optional."
                />
              </div>

              <Input
                label="Address"
                value={form.address}
                onChange={set('address')}
                placeholder="Balkumari, Lalitpur"
                required
              />

              <div className="grid gap-4 sm:grid-cols-2">
                <Input
                  label="City"
                  value={form.city}
                  onChange={set('city')}
                  placeholder="Lalitpur"
                  required
                />
                <Input
                  label="Country"
                  value={form.country}
                  onChange={set('country')}
                  placeholder="Nepal"
                  required
                />
              </div>

              {creating && (
                <FileInput
                  label="Business logo"
                  onFile={setImage}
                  hint={image ? image.name : 'JPG or PNG, required on creation.'}
                  required
                />
              )}

              <div className="flex gap-2 border-t border-slate-100 pt-4">
                <Button type="submit" loading={saving}>
                  {creating ? 'Create profile' : 'Save changes'}
                </Button>
                {!creating && (
                  <Button variant="secondary" onClick={() => setEditing(false)} disabled={saving}>
                    Cancel
                  </Button>
                )}
              </div>
            </form>
          </CardBody>
        </Card>
      </>
    )
  }

  return (
    <>
      <PageHeader
        title="Business profile"
        description="How your organization appears across EventConnect."
        action={
          <Button variant="secondary" onClick={startEdit}>
            <Pencil className="size-4" aria-hidden="true" />
            Edit
          </Button>
        }
      />

      <Card>
        <CardBody className="flex flex-wrap items-center gap-4">
          <span className="bg-brand-100 text-brand-700 grid size-16 shrink-0 place-items-center overflow-hidden rounded-xl text-lg font-semibold">
            {profile.profileImageUrl ? (
              <img src={profile.profileImageUrl} alt="" className="size-full object-cover" />
            ) : (
              initials(profile.businessName ?? 'B', '')
            )}
          </span>
          <div className="min-w-0 flex-1">
            <div className="flex flex-wrap items-center gap-2">
              <h2 className="truncate text-lg font-semibold text-slate-900">
                {profile.businessName}
              </h2>
              <Badge>{profile.organizerStatus}</Badge>
            </div>
            <p className="text-sm text-slate-500">{profile.businessEmail}</p>
            <p className="mt-0.5 text-xs text-slate-400">
              Organizer since {formatDate(profile.createdAt)}
            </p>
          </div>
        </CardBody>
      </Card>

      <Card className="mt-5">
        <CardHeader title="Details" />
        <CardBody>
          <dl className="grid gap-4 sm:grid-cols-2">
            <Detail label="Business type">{titleCase(profile.organizerType) || '—'}</Detail>
            <Detail label="Phone">{profile.phoneNum || '—'}</Detail>
            <Detail label="PAN number">{profile.panNumber || '—'}</Detail>
            <Detail label="Website">
              {profile.websiteUrl ? (
                <a
                  href={
                    profile.websiteUrl.startsWith('http')
                      ? profile.websiteUrl
                      : `https://${profile.websiteUrl}`
                  }
                  target="_blank"
                  rel="noreferrer"
                  className="text-brand-600 hover:text-brand-700"
                >
                  {profile.websiteUrl}
                </a>
              ) : (
                '—'
              )}
            </Detail>
            <Detail label="Address">{profile.address || '—'}</Detail>
            <Detail label="Location">
              {[profile.city, profile.country].filter(Boolean).join(', ') || '—'}
            </Detail>
          </dl>
        </CardBody>
      </Card>

      {profile.organizerStatus !== 'ACTIVE' && (
        <div className="mt-5 flex gap-3 rounded-xl bg-amber-50 p-4 ring-1 ring-amber-200">
          <Building2 className="mt-0.5 size-5 shrink-0 text-amber-600" aria-hidden="true" />
          <div>
            <p className="text-sm font-medium text-amber-800">Awaiting administrator approval</p>
            <p className="mt-0.5 text-sm text-amber-700">
              Your account is {profile.organizerStatus.toLowerCase()}. An administrator must set it
              to active before your events are visible to attendees.
            </p>
          </div>
        </div>
      )}
    </>
  )
}

function Detail({ label, children }) {
  return (
    <div>
      <dt className="text-xs font-medium tracking-wide text-slate-400 uppercase">{label}</dt>
      <dd className="mt-0.5 text-sm font-medium break-words text-slate-800">{children}</dd>
    </div>
  )
}
