import { useCallback, useState } from 'react'
import { Pencil, Plus, Shapes, Trash2 } from 'lucide-react'
import { PageHeader } from '@/layouts/DashboardLayout'
import Badge from '@/components/ui/Badge'
import Button from '@/components/ui/Button'
import Card from '@/components/ui/Card'
import { FileInput, Input, Select } from '@/components/ui/Field'
import Modal, { ConfirmModal } from '@/components/ui/Modal'
import { EmptyState, ErrorState, LoadingState } from '@/components/ui/States'
import { Pagination, TableWrap, Td, Th } from '@/components/ui/Table'
import { categoryApi } from '@/api'
import { useAsync } from '@/hooks/useAsync'
import { useToast } from '@/hooks/useToast'
import { CATEGORY_STATUS } from '@/lib/constants'
import { formatDate } from '@/lib/format'

const EMPTY = { name: '', slug: '', displayOrder: 0, status: 'ACTIVE', isFeatured: 'false' }

/** Slugs must match ^[a-z0-9-]*$ on the backend. */
const slugify = (value) =>
  value
    .toLowerCase()
    .trim()
    .replace(/[^a-z0-9]+/g, '-')
    .replace(/(^-|-$)/g, '')

export default function AdminCategories() {
  const toast = useToast()
  const [page, setPage] = useState(0)
  const load = useCallback(() => categoryApi.list(page, 20), [page])
  const { data, loading, error, reload } = useAsync(load)

  const [editor, setEditor] = useState(null) // null | { mode, category }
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

  const openEdit = (category) => {
    setForm({
      name: category.name ?? '',
      slug: category.slug ?? '',
      displayOrder: category.displayOrder ?? 0,
      status: category.status ?? 'ACTIVE',
      isFeatured: String(Boolean(category.isFeatured)),
    })
    setFormError(null)
    setEditor({ mode: 'edit', category })
  }

  const set = (key) => (e) => setForm((f) => ({ ...f, [key]: e.target.value }))

  const save = async () => {
    setFormError(null)
    const payload = {
      name: form.name,
      slug: form.slug || slugify(form.name),
      displayOrder: Number(form.displayOrder),
      status: form.status,
      isFeatured: form.isFeatured === 'true',
    }

    if (editor.mode === 'create' && !image) {
      setFormError('A category image is required.')
      return
    }

    setSaving(true)
    try {
      if (editor.mode === 'create') {
        await categoryApi.create(payload, image)
        toast.success('Category created.')
      } else {
        await categoryApi.update(editor.category.id, payload)
        toast.success('Category updated.')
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
      await categoryApi.remove(deleteTarget.id)
      toast.success('Category deleted.')
      setDeleteTarget(null)
      reload()
    } catch (err) {
      toast.error(err.message)
    } finally {
      setDeleting(false)
    }
  }

  if (loading) return <LoadingState label="Loading categories…" />

  return (
    <>
      <PageHeader
        title="Categories"
        description="The taxonomy organizers pick from when publishing events."
        action={
          <Button onClick={openCreate}>
            <Plus className="size-4" aria-hidden="true" />
            New category
          </Button>
        }
      />

      {error ? (
        <ErrorState error={error} onRetry={reload} />
      ) : !data?.content?.length ? (
        <EmptyState
          icon={Shapes}
          title="No categories yet"
          description="Add categories so organizers can classify their events."
          action={<Button onClick={openCreate}>Create the first one</Button>}
        />
      ) : (
        <Card className="overflow-hidden">
          <TableWrap>
            <thead>
              <tr>
                <Th>Category</Th>
                <Th>Slug</Th>
                <Th>Order</Th>
                <Th>Featured</Th>
                <Th>Status</Th>
                <Th>Created</Th>
                <Th className="text-right">Actions</Th>
              </tr>
            </thead>
            <tbody>
              {data.content.map((c) => (
                <tr key={c.id} className="hover:bg-slate-50">
                  <Td>
                    <div className="flex items-center gap-3">
                      <div className="size-9 shrink-0 overflow-hidden rounded-lg bg-slate-100">
                        {c.categoryImg && (
                          <img src={c.categoryImg} alt="" className="size-full object-cover" />
                        )}
                      </div>
                      <span className="font-medium text-slate-900">{c.name}</span>
                    </div>
                  </Td>
                  <Td className="font-mono text-xs text-slate-500">{c.slug || '—'}</Td>
                  <Td>{c.displayOrder}</Td>
                  <Td>{c.isFeatured ? <Badge tone="brand">Featured</Badge> : '—'}</Td>
                  <Td>
                    <Badge>{c.status}</Badge>
                  </Td>
                  <Td className="text-xs whitespace-nowrap">{formatDate(c.createdAt)}</Td>
                  <Td>
                    <div className="flex justify-end gap-1">
                      <button
                        type="button"
                        onClick={() => openEdit(c)}
                        className="hover:text-brand-700 rounded-lg p-2 text-slate-400 transition hover:bg-slate-100"
                        aria-label={`Edit ${c.name}`}
                      >
                        <Pencil className="size-4" />
                      </button>
                      <button
                        type="button"
                        onClick={() => setDeleteTarget(c)}
                        className="rounded-lg p-2 text-slate-400 transition hover:bg-red-50 hover:text-red-600"
                        aria-label={`Delete ${c.name}`}
                      >
                        <Trash2 className="size-4" />
                      </button>
                    </div>
                  </Td>
                </tr>
              ))}
            </tbody>
          </TableWrap>
          <Pagination
            page={data.page}
            totalPages={data.totalPages}
            totalElements={data.totalElements}
            onChange={setPage}
          />
        </Card>
      )}

      <Modal
        open={Boolean(editor)}
        onClose={() => setEditor(null)}
        title={editor?.mode === 'create' ? 'New category' : 'Edit category'}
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
            label="Name"
            value={form.name}
            onChange={(e) =>
              setForm((f) => ({
                ...f,
                name: e.target.value,
                // Keep the slug in step until it is edited by hand.
                slug: f.slug === slugify(f.name) || !f.slug ? slugify(e.target.value) : f.slug,
              }))
            }
            placeholder="Music & Concerts"
            maxLength={100}
            required
          />
          <Input
            label="Slug"
            value={form.slug}
            onChange={set('slug')}
            placeholder="music-concerts"
            hint="Lowercase letters, numbers and hyphens only."
            maxLength={120}
          />
          <div className="grid gap-4 sm:grid-cols-2">
            <Input
              label="Display order"
              type="number"
              min="0"
              value={form.displayOrder}
              onChange={set('displayOrder')}
              required
            />
            <Select
              label="Status"
              value={form.status}
              onChange={set('status')}
              options={CATEGORY_STATUS}
            />
          </div>
          <Select
            label="Featured"
            value={form.isFeatured}
            onChange={set('isFeatured')}
            options={[
              { value: 'false', label: 'No' },
              { value: 'true', label: 'Yes — show on the home page' },
            ]}
          />
          {editor?.mode === 'create' && (
            <FileInput
              label="Category image"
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
        description="Events already assigned to this category may be affected."
        confirmLabel="Delete category"
      />
    </>
  )
}
