import { useCallback, useState } from 'react'
import { Building2, MapPin, Pencil, Plus, Trash2, Users } from 'lucide-react'
import { PageHeader } from '@/layouts/DashboardLayout'
import Button from '@/components/ui/Button'
import Card from '@/components/ui/Card'
import { FileInput, Input } from '@/components/ui/Field'
import Modal, { ConfirmModal } from '@/components/ui/Modal'
import { EmptyState, ErrorState, LoadingState } from '@/components/ui/States'
import { Pagination } from '@/components/ui/Table'
import { venueApi } from '@/api'
import { useAsync } from '@/hooks/useAsync'
import { useToast } from '@/hooks/useToast'

const EMPTY = {
  name: '',
  address: '',
  city: '',
  state: '',
  country: 'Nepal',
  postalCode: '',
  capacity: '',
}

export default function AdminVenues() {
  const toast = useToast()
  const [page, setPage] = useState(0)
  const load = useCallback(() => venueApi.list(page, 12), [page])
  const { data, loading, error, reload } = useAsync(load)

  const [editor, setEditor] = useState(null)
  const [form, setForm] = useState(EMPTY)
  const [image, setImage] = useState(null)
  const [formError, setFormError] = useState(null)
  const [saving, setSaving] = useState(false)
  const [deleteTarget, setDeleteTarget] = useState(null)
  const [deleting, setDeleting] = useState(false)

  const openCreate = () => {
    setForm(EMPTY)
    setImage(null)
    setFormError(null)
    setEditor({ mode: 'create' })
  }

  const openEdit = (venue) => {
    setForm({
      name: venue.name ?? '',
      address: venue.address ?? '',
      city: venue.city ?? '',
      state: venue.state ?? '',
      country: venue.country ?? 'Nepal',
      postalCode: venue.postalCode ?? '',
      capacity: venue.capacity ?? '',
    })
    setFormError(null)
    setEditor({ mode: 'edit', venue })
  }

  const set = (key) => (e) => setForm((f) => ({ ...f, [key]: e.target.value }))

  const save = async () => {
    setFormError(null)
    if (editor.mode === 'create' && !image) {
      setFormError('A venue image is required.')
      return
    }

    const payload = { ...form, capacity: Number(form.capacity) }
    setSaving(true)
    try {
      if (editor.mode === 'create') {
        await venueApi.create(payload, image)
        toast.success('Venue created.')
      } else {
        await venueApi.update(editor.venue.id, payload)
        toast.success('Venue updated.')
      }
      setEditor(null)
      reload()
    } catch (err) {
      setFormError(err.message)
    } finally {
      setSaving(false)
    }
  }

  const confirmDelete = async () => {
    setDeleting(true)
    try {
      await venueApi.remove(deleteTarget.id)
      toast.success('Venue deleted.')
      setDeleteTarget(null)
      reload()
    } catch (err) {
      toast.error(err.message)
    } finally {
      setDeleting(false)
    }
  }

  if (loading) return <LoadingState label="Loading venues…" />

  return (
    <>
      <PageHeader
        title="Venues"
        description="Locations organizers can host their events at."
        action={
          <Button onClick={openCreate}>
            <Plus className="size-4" aria-hidden="true" />
            New venue
          </Button>
        }
      />

      {error ? (
        <ErrorState error={error} onRetry={reload} />
      ) : !data?.content?.length ? (
        <EmptyState
          icon={Building2}
          title="No venues yet"
          description="Add venues so organizers have somewhere to host events."
          action={<Button onClick={openCreate}>Create the first one</Button>}
        />
      ) : (
        <>
          <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
            {data.content.map((venue) => (
              <Card key={venue.id} className="overflow-hidden">
                <div className="aspect-16/9 bg-slate-100">
                  {venue.venueImg ? (
                    <img src={venue.venueImg} alt="" className="size-full object-cover" />
                  ) : (
                    <div className="grid size-full place-items-center">
                      <Building2 className="size-8 text-slate-300" aria-hidden="true" />
                    </div>
                  )}
                </div>
                <div className="p-4">
                  <h3 className="truncate font-semibold text-slate-900">{venue.name}</h3>
                  <p className="mt-1.5 flex items-start gap-1.5 text-sm text-slate-500">
                    <MapPin className="mt-0.5 size-3.5 shrink-0" aria-hidden="true" />
                    <span className="line-clamp-2">
                      {[venue.address, venue.city, venue.country].filter(Boolean).join(', ')}
                    </span>
                  </p>
                  <p className="mt-1 flex items-center gap-1.5 text-sm text-slate-500">
                    <Users className="size-3.5 shrink-0" aria-hidden="true" />
                    Capacity {venue.capacity?.toLocaleString() ?? '—'}
                  </p>

                  <div className="mt-3 flex gap-1.5 border-t border-slate-100 pt-3">
                    <Button variant="ghost" size="sm" onClick={() => openEdit(venue)}>
                      <Pencil className="size-3.5" aria-hidden="true" />
                      Edit
                    </Button>
                    <Button
                      variant="ghost"
                      size="sm"
                      onClick={() => setDeleteTarget(venue)}
                      className="text-red-600 hover:bg-red-50"
                    >
                      <Trash2 className="size-3.5" aria-hidden="true" />
                      Delete
                    </Button>
                  </div>
                </div>
              </Card>
            ))}
          </div>
          <Pagination
            page={data.page}
            totalPages={data.totalPages}
            totalElements={data.totalElements}
            onChange={setPage}
            className="mt-4"
          />
        </>
      )}

      <Modal
        open={Boolean(editor)}
        onClose={() => setEditor(null)}
        title={editor?.mode === 'create' ? 'New venue' : 'Edit venue'}
        footer={
          <>
            <Button variant="secondary" onClick={() => setEditor(null)} disabled={saving}>
              Cancel
            </Button>
            <Button onClick={save} loading={saving}>
              {editor?.mode === 'create' ? 'Create' : 'Save changes'}
            </Button>
          </>
        }
      >
        <div className="space-y-4">
          {formError && (
            <p className="rounded-lg bg-red-50 p-3 text-sm text-red-700 ring-1 ring-red-100">
              {formError}
            </p>
          )}
          <Input
            label="Venue name"
            value={form.name}
            onChange={set('name')}
            placeholder="Bhrikutimandap Exhibition Hall"
            maxLength={120}
            required
          />
          <Input
            label="Address"
            value={form.address}
            onChange={set('address')}
            placeholder="Bhrikutimandap, Kathmandu"
            maxLength={255}
            required
          />
          <div className="grid gap-4 sm:grid-cols-2">
            <Input label="City" value={form.city} onChange={set('city')} placeholder="Kathmandu" required />
            <Input label="State" value={form.state} onChange={set('state')} placeholder="Bagmati" required />
          </div>
          <div className="grid gap-4 sm:grid-cols-3">
            <Input
              label="Country"
              value={form.country}
              onChange={set('country')}
              placeholder="Nepal"
              required
            />
            <Input
              label="Postal code"
              value={form.postalCode}
              onChange={set('postalCode')}
              placeholder="44600"
              maxLength={20}
              required
            />
            <Input
              label="Capacity"
              type="number"
              min="1"
              value={form.capacity}
              onChange={set('capacity')}
              placeholder="500"
              required
            />
          </div>
          {editor?.mode === 'create' && (
            <FileInput
              label="Venue image"
              onFile={setImage}
              hint={image ? image.name : 'Required by the server.'}
              required
            />
          )}
        </div>
      </Modal>

      <ConfirmModal
        open={Boolean(deleteTarget)}
        onClose={() => setDeleteTarget(null)}
        onConfirm={confirmDelete}
        loading={deleting}
        title={`Delete "${deleteTarget?.name}"?`}
        description="Events already scheduled at this venue may be affected."
        confirmLabel="Delete venue"
      />
    </>
  )
}
