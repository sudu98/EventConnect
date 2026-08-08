import { useCallback, useMemo, useState } from 'react'
import { CheckCircle2, Search, ShieldOff, UserCog } from 'lucide-react'
import { PageHeader } from '@/layouts/DashboardLayout'
import Badge from '@/components/ui/Badge'
import Button from '@/components/ui/Button'
import Card from '@/components/ui/Card'
import { EmptyState, ErrorState, LoadingState } from '@/components/ui/States'
import { Pagination, TableWrap, Td, Th } from '@/components/ui/Table'
import { organizerApi } from '@/api'
import { useAsync } from '@/hooks/useAsync'
import { useToast } from '@/hooks/useToast'
import { formatDate, initials, titleCase } from '@/lib/format'

export default function AdminOrganizers() {
  const toast = useToast()
  const [page, setPage] = useState(0)
  const [query, setQuery] = useState('')
  const [busyId, setBusyId] = useState(null)

  const load = useCallback(() => organizerApi.list(page, 20), [page])
  const { data, loading, error, reload } = useAsync(load)

  const rows = useMemo(() => {
    const list = data?.content ?? []
    if (!query.trim()) return list
    const q = query.toLowerCase()
    return list.filter((o) =>
      `${o.businessName} ${o.businessEmail} ${o.city} ${o.email}`.toLowerCase().includes(q),
    )
  }, [data, query])

  const pending = useMemo(
    () => (data?.content ?? []).filter((o) => o.organizerStatus !== 'ACTIVE').length,
    [data],
  )

  const setStatus = async (organizer, status) => {
    setBusyId(organizer.id)
    try {
      await organizerApi.setStatus(organizer.id, status)
      toast.success(`${organizer.businessName} is now ${status.toLowerCase()}.`)
      reload()
    } catch (err) {
      toast.error(err.message)
    } finally {
      setBusyId(null)
    }
  }

  if (loading) return <LoadingState label="Loading organizers…" />

  return (
    <>
      <PageHeader
        title="Organizers"
        description="Approve, suspend and review the businesses running events."
      />

      {pending > 0 && (
        <div className="mb-5 rounded-xl bg-amber-50 p-4 ring-1 ring-amber-200">
          <p className="text-sm text-amber-800">
            <span className="font-medium">{pending}</span> organizer{pending > 1 ? 's' : ''} on this
            page {pending > 1 ? 'are' : 'is'} not active yet. Activate them so their events go live.
          </p>
        </div>
      )}

      <div className="relative mb-5 max-w-md">
        <Search
          className="pointer-events-none absolute top-1/2 left-3 size-4.5 -translate-y-1/2 text-slate-400"
          aria-hidden="true"
        />
        <input
          value={query}
          onChange={(e) => setQuery(e.target.value)}
          placeholder="Search this page by business, email or city…"
          aria-label="Search organizers"
          className="focus:border-brand-500 focus:ring-brand-100 h-10 w-full rounded-lg border border-slate-300 pr-3 pl-10 text-sm focus:ring-2"
        />
      </div>

      {error ? (
        <ErrorState error={error} onRetry={reload} />
      ) : rows.length === 0 ? (
        <EmptyState
          icon={UserCog}
          title="No organizers found"
          description="Organizers appear here once they create a business profile."
        />
      ) : (
        <Card className="overflow-hidden">
          <TableWrap>
            <thead>
              <tr>
                <Th>Business</Th>
                <Th>Contact</Th>
                <Th>Type</Th>
                <Th>Location</Th>
                <Th>Status</Th>
                <Th className="text-right">Actions</Th>
              </tr>
            </thead>
            <tbody>
              {rows.map((org) => (
                <tr key={org.id} className="hover:bg-slate-50">
                  <Td>
                    <div className="flex items-center gap-3">
                      <span className="bg-brand-100 text-brand-700 grid size-9 shrink-0 place-items-center overflow-hidden rounded-lg text-xs font-semibold">
                        {org.profileImageUrl ? (
                          <img src={org.profileImageUrl} alt="" className="size-full object-cover" />
                        ) : (
                          initials(org.businessName ?? 'B', '')
                        )}
                      </span>
                      <div className="min-w-0">
                        <p className="truncate font-medium text-slate-900">{org.businessName}</p>
                        <p className="truncate text-xs text-slate-400">
                          PAN {org.panNumber ?? '—'} · joined {formatDate(org.createdAt)}
                        </p>
                      </div>
                    </div>
                  </Td>
                  <Td>
                    <p className="truncate text-slate-700">{org.businessEmail}</p>
                    <p className="text-xs text-slate-400">{org.phoneNum}</p>
                  </Td>
                  <Td className="text-xs">{titleCase(org.organizerType)}</Td>
                  <Td className="text-xs">
                    {[org.city, org.country].filter(Boolean).join(', ') || '—'}
                  </Td>
                  <Td>
                    <Badge>{org.organizerStatus}</Badge>
                  </Td>
                  <Td>
                    <div className="flex justify-end gap-1.5">
                      {org.organizerStatus !== 'ACTIVE' ? (
                        <Button
                          size="sm"
                          onClick={() => setStatus(org, 'ACTIVE')}
                          loading={busyId === org.id}
                        >
                          <CheckCircle2 className="size-3.5" aria-hidden="true" />
                          Activate
                        </Button>
                      ) : (
                        <Button
                          size="sm"
                          variant="secondary"
                          onClick={() => setStatus(org, 'SUSPENDED')}
                          loading={busyId === org.id}
                        >
                          <ShieldOff className="size-3.5" aria-hidden="true" />
                          Suspend
                        </Button>
                      )}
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
    </>
  )
}
