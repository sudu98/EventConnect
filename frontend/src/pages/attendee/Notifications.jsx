import { useCallback, useState } from 'react'
import { BellOff, Check, CheckCheck } from 'lucide-react'
import Badge from '@/components/ui/Badge'
import Button from '@/components/ui/Button'
import Card from '@/components/ui/Card'
import { EmptyState, ErrorState, LoadingState } from '@/components/ui/States'
import { Pagination } from '@/components/ui/Table'
import { notificationApi } from '@/api'
import { useAsync } from '@/hooks/useAsync'
import { useAuth } from '@/hooks/useAuth'
import { useToast } from '@/hooks/useToast'
import { NOTIFICATION_STATUS, NOTIFICATION_TYPES } from '@/lib/constants'
import { formatDateTime, titleCase } from '@/lib/format'

const PAGE_SIZE = 15

/**
 * The API exposes "by status" and "by type" as separate endpoints and has no
 * combined filter, so this is one selector rather than two — picking a status
 * and a type at once is not something the backend can answer.
 */
export default function Notifications() {
  const { session } = useAuth()
  const toast = useToast()
  const userId = session?.userId

  const [filter, setFilter] = useState('')
  const [page, setPage] = useState(0)
  const [busyId, setBusyId] = useState(null)

  const load = useCallback(() => {
    if (!userId) return null
    const [kind, value] = filter.split(':')
    if (kind === 'status') return notificationApi.byStatus(userId, value, page, PAGE_SIZE)
    if (kind === 'type') return notificationApi.byType(userId, value, page, PAGE_SIZE)
    return notificationApi.byUser(userId, page, PAGE_SIZE)
  }, [userId, filter, page])

  const { data, loading, error, reload } = useAsync(load)

  const markOne = async (id) => {
    setBusyId(id)
    try {
      await notificationApi.markRead(id)
      reload()
    } catch (err) {
      toast.error(err.message)
    } finally {
      setBusyId(null)
    }
  }

  const markAll = async () => {
    try {
      await notificationApi.markAllRead(userId)
      toast.success('All notifications marked as read.')
      reload()
    } catch (err) {
      toast.error(err.message)
    }
  }

  if (loading) return <LoadingState label="Loading notifications…" />

  const items = data?.content ?? []

  return (
    <div className="mx-auto max-w-3xl px-4 py-8 sm:px-6 lg:px-8">
      <div className="flex flex-wrap items-end justify-between gap-3">
        <div>
          <h1 className="text-2xl font-bold tracking-tight text-slate-900">Notifications</h1>
          <p className="mt-1 text-sm text-slate-500">
            Everything EventConnect has sent you, newest first.
          </p>
        </div>
        <Button variant="secondary" size="sm" onClick={markAll}>
          <CheckCheck className="size-4" aria-hidden="true" />
          Mark all read
        </Button>
      </div>

      <div className="mt-5">
        <select
          value={filter}
          onChange={(e) => {
            setFilter(e.target.value)
            setPage(0)
          }}
          aria-label="Filter notifications"
          className="focus:border-brand-500 h-10 rounded-lg border border-slate-300 bg-white px-3 text-sm text-slate-700"
        >
          <option value="">All notifications</option>
          <optgroup label="By status">
            {NOTIFICATION_STATUS.map((s) => (
              <option key={s} value={`status:${s}`}>
                {titleCase(s)}
              </option>
            ))}
          </optgroup>
          <optgroup label="By channel">
            {NOTIFICATION_TYPES.map((t) => (
              <option key={t} value={`type:${t}`}>
                {titleCase(t)}
              </option>
            ))}
          </optgroup>
        </select>
      </div>

      <div className="mt-5">
        {error ? (
          <ErrorState error={error} onRetry={reload} />
        ) : items.length === 0 ? (
          <EmptyState
            icon={BellOff}
            title="Nothing here"
            description={
              filter
                ? 'No notifications match this filter.'
                : 'Booking confirmations and event updates will show up here.'
            }
            action={
              filter && (
                <Button variant="secondary" size="sm" onClick={() => setFilter('')}>
                  Show all
                </Button>
              )
            }
          />
        ) : (
          <Card className="overflow-hidden">
            <ul>
              {items.map((n) => (
                <li
                  key={n.id}
                  className={`flex gap-3 border-b border-slate-100 p-4 last:border-0 ${
                    n.status !== 'READ' ? 'bg-brand-50/40' : ''
                  }`}
                >
                  <div className="min-w-0 flex-1">
                    <div className="flex flex-wrap items-center gap-2">
                      <p className="font-medium text-slate-900">{n.subject ?? titleCase(n.type)}</p>
                      <Badge>{n.status}</Badge>
                      <Badge tone="slate">{titleCase(n.type)}</Badge>
                    </div>
                    <p className="mt-1 text-sm text-slate-600">{n.message}</p>
                    <p className="mt-1.5 text-xs text-slate-400">{formatDateTime(n.createdAt)}</p>
                  </div>

                  {n.status !== 'READ' && (
                    <Button
                      variant="ghost"
                      size="sm"
                      className="shrink-0"
                      loading={busyId === n.id}
                      onClick={() => markOne(n.id)}
                    >
                      <Check className="size-3.5" aria-hidden="true" />
                      Read
                    </Button>
                  )}
                </li>
              ))}
            </ul>
            <Pagination
              page={data.page}
              totalPages={data.totalPages}
              totalElements={data.totalElements}
              onChange={setPage}
            />
          </Card>
        )}
      </div>
    </div>
  )
}
