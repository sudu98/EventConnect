import { useCallback, useMemo, useState } from 'react'
import { Search, Shield, Trash2, Users } from 'lucide-react'
import { PageHeader } from '@/layouts/DashboardLayout'
import Badge from '@/components/ui/Badge'
import Button from '@/components/ui/Button'
import Card from '@/components/ui/Card'
import { Select } from '@/components/ui/Field'
import Modal, { ConfirmModal } from '@/components/ui/Modal'
import { EmptyState, ErrorState, LoadingState } from '@/components/ui/States'
import { Pagination, TableWrap, Td, Th } from '@/components/ui/Table'
import { userApi } from '@/api'
import { useAsync } from '@/hooks/useAsync'
import { useAuth } from '@/hooks/useAuth'
import { useToast } from '@/hooks/useToast'
import { ROLES, USER_STATUS } from '@/lib/constants'
import { formatDate, initials } from '@/lib/format'

export default function AdminUsers() {
  const toast = useToast()
  const { session } = useAuth()
  const [page, setPage] = useState(0)
  const [query, setQuery] = useState('')
  const [roleFilter, setRoleFilter] = useState('')

  const load = useCallback(() => userApi.list(page, 20), [page])
  const { data, loading, error, reload } = useAsync(load)

  const [editing, setEditing] = useState(null)
  const [editForm, setEditForm] = useState({ role: '', status: '' })
  const [saving, setSaving] = useState(false)
  const [deleteTarget, setDeleteTarget] = useState(null)
  const [deleting, setDeleting] = useState(false)

  const rows = useMemo(() => {
    let list = data?.content ?? []
    if (roleFilter) list = list.filter((u) => u.role === roleFilter)
    if (query.trim()) {
      const q = query.toLowerCase()
      list = list.filter((u) =>
        `${u.firstName} ${u.lastName} ${u.email}`.toLowerCase().includes(q),
      )
    }
    return list
  }, [data, roleFilter, query])

  const openEdit = (user) => {
    setEditing(user)
    setEditForm({ role: user.role, status: user.status ?? 'ACTIVE' })
  }

  const saveEdit = async () => {
    setSaving(true)
    try {
      await userApi.adminUpdate(editing.id, editForm)
      toast.success(`${editing.email} updated.`)
      setEditing(null)
      reload()
    } catch (err) {
      toast.error(err.message)
    } finally {
      setSaving(false)
    }
  }

  const confirmDelete = async () => {
    setDeleting(true)
    try {
      await userApi.remove(deleteTarget.id)
      toast.success(`${deleteTarget.email} removed.`)
      setDeleteTarget(null)
      reload()
    } catch (err) {
      toast.error(err.message)
    } finally {
      setDeleting(false)
    }
  }

  if (loading) return <LoadingState label="Loading users…" />

  return (
    <>
      <PageHeader title="Users" description="Every account registered on the platform." />

      <div className="mb-5 flex flex-wrap gap-3">
        <div className="relative min-w-56 flex-1">
          <Search
            className="pointer-events-none absolute top-1/2 left-3 size-4.5 -translate-y-1/2 text-slate-400"
            aria-hidden="true"
          />
          <input
            value={query}
            onChange={(e) => setQuery(e.target.value)}
            placeholder="Search this page by name or email…"
            aria-label="Search users"
            className="focus:border-brand-500 focus:ring-brand-100 h-10 w-full rounded-lg border border-slate-300 pr-3 pl-10 text-sm focus:ring-2"
          />
        </div>
        <select
          value={roleFilter}
          onChange={(e) => setRoleFilter(e.target.value)}
          aria-label="Filter by role"
          className="h-10 rounded-lg border border-slate-300 bg-white px-3 text-sm text-slate-700"
        >
          <option value="">All roles</option>
          {Object.values(ROLES).map((r) => (
            <option key={r} value={r}>
              {r}
            </option>
          ))}
        </select>
      </div>

      {error ? (
        <ErrorState error={error} onRetry={reload} />
      ) : rows.length === 0 ? (
        <EmptyState icon={Users} title="No users match" description="Try a different search." />
      ) : (
        <Card className="overflow-hidden">
          <TableWrap>
            <thead>
              <tr>
                <Th>User</Th>
                <Th>Role</Th>
                <Th>Status</Th>
                <Th>Joined</Th>
                <Th className="text-right">Actions</Th>
              </tr>
            </thead>
            <tbody>
              {rows.map((user) => (
                <tr key={user.id} className="hover:bg-slate-50">
                  <Td>
                    <div className="flex items-center gap-3">
                      <span className="bg-brand-100 text-brand-700 grid size-9 shrink-0 place-items-center rounded-full text-xs font-semibold">
                        {initials(user.firstName, user.lastName)}
                      </span>
                      <div className="min-w-0">
                        <p className="truncate font-medium text-slate-900">
                          {user.firstName} {user.lastName}
                          {user.id === session?.userId && (
                            <span className="ml-1.5 text-xs font-normal text-slate-400">(you)</span>
                          )}
                        </p>
                        <p className="truncate text-xs text-slate-400">{user.email}</p>
                      </div>
                    </div>
                  </Td>
                  <Td>
                    <Badge tone={user.role === 'ADMIN' ? 'brand' : 'slate'}>{user.role}</Badge>
                  </Td>
                  <Td>
                    <Badge>{user.status}</Badge>
                  </Td>
                  <Td className="text-xs whitespace-nowrap">{formatDate(user.createdAt)}</Td>
                  <Td>
                    <div className="flex justify-end gap-1">
                      <button
                        type="button"
                        onClick={() => openEdit(user)}
                        className="hover:text-brand-700 rounded-lg p-2 text-slate-400 transition hover:bg-slate-100"
                        aria-label={`Change role and status for ${user.email}`}
                      >
                        <Shield className="size-4" />
                      </button>
                      <button
                        type="button"
                        onClick={() => setDeleteTarget(user)}
                        disabled={user.id === session?.userId}
                        className="rounded-lg p-2 text-slate-400 transition hover:bg-red-50 hover:text-red-600 disabled:cursor-not-allowed disabled:opacity-30"
                        aria-label={`Delete ${user.email}`}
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
        open={Boolean(editing)}
        onClose={() => setEditing(null)}
        title="Change role and status"
        description={editing?.email}
        size="sm"
        footer={
          <>
            <Button variant="secondary" onClick={() => setEditing(null)} disabled={saving}>
              Cancel
            </Button>
            <Button onClick={saveEdit} loading={saving}>
              Save
            </Button>
          </>
        }
      >
        <div className="space-y-4">
          <Select
            label="Role"
            value={editForm.role}
            onChange={(e) => setEditForm((f) => ({ ...f, role: e.target.value }))}
            options={Object.values(ROLES)}
          />
          <Select
            label="Status"
            value={editForm.status}
            onChange={(e) => setEditForm((f) => ({ ...f, status: e.target.value }))}
            options={USER_STATUS}
          />
        </div>
      </Modal>

      <ConfirmModal
        open={Boolean(deleteTarget)}
        onClose={() => setDeleteTarget(null)}
        onConfirm={confirmDelete}
        loading={deleting}
        title={`Delete ${deleteTarget?.email}?`}
        description="The account will be marked deleted and lose access immediately."
        confirmLabel="Delete user"
      />
    </>
  )
}
