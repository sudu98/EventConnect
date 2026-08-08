import { useState } from 'react'
import { Link } from 'react-router-dom'
import { CalendarPlus, ExternalLink, Pencil, Trash2 } from 'lucide-react'
import { PageHeader } from '@/layouts/DashboardLayout'
import Badge from '@/components/ui/Badge'
import Button from '@/components/ui/Button'
import Card from '@/components/ui/Card'
import { ConfirmModal } from '@/components/ui/Modal'
import { EmptyState, ErrorState, LoadingState } from '@/components/ui/States'
import { TableWrap, Td, Th } from '@/components/ui/Table'
import { eventApi } from '@/api'
import { useAuth } from '@/hooks/useAuth'
import { useOrganizerData } from '@/hooks/useOrganizerData'
import { useToast } from '@/hooks/useToast'
import { formatDateTime, formatMoney } from '@/lib/format'

export default function OrganizerEvents() {
  const { organizerId } = useAuth()
  const { events, bookings, loading, error, reload } = useOrganizerData(organizerId)
  const toast = useToast()
  const [target, setTarget] = useState(null)
  const [deleting, setDeleting] = useState(false)

  const remove = async () => {
    setDeleting(true)
    try {
      await eventApi.remove(target.id)
      toast.success(`"${target.title}" deleted.`)
      setTarget(null)
      reload()
    } catch (err) {
      toast.error(err.message)
    } finally {
      setDeleting(false)
    }
  }

  if (loading) return <LoadingState label="Loading your events…" />

  return (
    <>
      <PageHeader
        title="My events"
        description="Create, edit and retire the events you run."
        action={
          <Button to="/organizer/events/new">
            <CalendarPlus className="size-4" aria-hidden="true" />
            New event
          </Button>
        }
      />

      {error ? (
        <ErrorState error={error} onRetry={reload} />
      ) : events.length === 0 ? (
        <EmptyState
          icon={CalendarPlus}
          title="No events yet"
          description="Publish your first event and start selling tickets in minutes."
          action={<Button to="/organizer/events/new">Create your first event</Button>}
        />
      ) : (
        <Card className="overflow-hidden">
          <TableWrap>
            <thead>
              <tr>
                <Th>Event</Th>
                <Th>Schedule</Th>
                <Th>Price</Th>
                <Th>Status</Th>
                <Th>Bookings</Th>
                <Th className="text-right">Actions</Th>
              </tr>
            </thead>
            <tbody>
              {events.map((event) => {
                const count = bookings.filter((b) => b.eventId === event.id).length
                return (
                  <tr key={event.id} className="hover:bg-slate-50">
                    <Td>
                      <div className="flex items-center gap-3">
                        <div className="size-10 shrink-0 overflow-hidden rounded-lg bg-slate-100">
                          {/* Square slot, so prefer the square upload. */}
                          {(event.eventImg || event.bannerImageUrl) && (
                            <img
                              src={event.eventImg || event.bannerImageUrl}
                              alt=""
                              className="size-full object-cover"
                            />
                          )}
                        </div>
                        <div className="min-w-0">
                          <p className="truncate font-medium text-slate-900">{event.title}</p>
                          <p className="truncate text-xs text-slate-400">
                            {event.categoryName} · {event.venueName}
                          </p>
                        </div>
                      </div>
                    </Td>
                    <Td className="whitespace-nowrap text-xs">
                      {formatDateTime(event.startDateTime)}
                      <span className="block text-slate-400">
                        to {formatDateTime(event.endDateTime)}
                      </span>
                    </Td>
                    <Td className="whitespace-nowrap">{formatMoney(event.basePrice)}</Td>
                    <Td>
                      <Badge>{event.status}</Badge>
                    </Td>
                    <Td className="font-medium">{count}</Td>
                    <Td>
                      <div className="flex justify-end gap-1">
                        <Link
                          to={`/events/${event.id}`}
                          target="_blank"
                          rel="noreferrer"
                          className="rounded-lg p-2 text-slate-400 transition hover:bg-slate-100 hover:text-slate-700"
                          aria-label={`Preview ${event.title}`}
                        >
                          <ExternalLink className="size-4" />
                        </Link>
                        <Link
                          to={`/organizer/events/${event.id}/edit`}
                          className="hover:text-brand-700 rounded-lg p-2 text-slate-400 transition hover:bg-slate-100"
                          aria-label={`Edit ${event.title}`}
                        >
                          <Pencil className="size-4" />
                        </Link>
                        <button
                          type="button"
                          onClick={() => setTarget(event)}
                          className="rounded-lg p-2 text-slate-400 transition hover:bg-red-50 hover:text-red-600"
                          aria-label={`Delete ${event.title}`}
                        >
                          <Trash2 className="size-4" />
                        </button>
                      </div>
                    </Td>
                  </tr>
                )
              })}
            </tbody>
          </TableWrap>
        </Card>
      )}

      <ConfirmModal
        open={Boolean(target)}
        onClose={() => setTarget(null)}
        onConfirm={remove}
        loading={deleting}
        title={`Delete "${target?.title}"?`}
        description="Attendees will no longer see this event."
        confirmLabel="Delete event"
      />
    </>
  )
}
