import { useCallback, useMemo, useState } from 'react'
import { Link } from 'react-router-dom'
import { CalendarX2, CreditCard, Ticket } from 'lucide-react'
import Badge from '@/components/ui/Badge'
import Button from '@/components/ui/Button'
import Card from '@/components/ui/Card'
import { ConfirmModal } from '@/components/ui/Modal'
import { EmptyState, ErrorState, LoadingState } from '@/components/ui/States'
import { bookingApi, eventApi } from '@/api'
import { useAsync } from '@/hooks/useAsync'
import { useAuth } from '@/hooks/useAuth'
import { useToast } from '@/hooks/useToast'
import { formatDateTime, formatMoney } from '@/lib/format'

const TABS = [
  { key: 'all', label: 'All' },
  { key: 'active', label: 'Awaiting payment' },
  { key: 'confirmed', label: 'Confirmed' },
  { key: 'cancelled', label: 'Cancelled' },
]

export default function MyBookings() {
  const { attendeeId, profileLoading } = useAuth()
  const toast = useToast()
  const [tab, setTab] = useState('all')
  const [cancelTarget, setCancelTarget] = useState(null)
  const [cancelling, setCancelling] = useState(false)

  const load = useCallback(async () => {
    if (!attendeeId) return { bookings: [], events: {} }

    // GET /bookings is not scoped to the caller on the backend, so filter here.
    // Remove this once the API exposes /bookings/mine.
    const all = []
    for (let page = 0; page < 10; page += 1) {
      const res = await bookingApi.list(page, 100)
      all.push(...res.content)
      if (res.last) break
    }
    const mine = all
      .filter((b) => b.attendeeId === attendeeId)
      .sort((a, b) => new Date(b.bookedAt ?? 0) - new Date(a.bookedAt ?? 0))

    const events = {}
    await Promise.all(
      [...new Set(mine.map((b) => b.eventId))].map(async (id) => {
        events[id] = await eventApi.getById(id).catch(() => null)
      }),
    )
    return { bookings: mine, events }
  }, [attendeeId])

  const { data, loading, error, reload } = useAsync(load)

  const filtered = useMemo(() => {
    const bookings = data?.bookings ?? []
    if (tab === 'confirmed') return bookings.filter((b) => b.bookingStatus === 'CONFIRMED')
    if (tab === 'cancelled')
      return bookings.filter((b) =>
        ['CANCELLED', 'REJECTED', 'EXPIRED', 'PAYMENT_FAILED'].includes(b.bookingStatus),
      )
    if (tab === 'active')
      return bookings.filter((b) =>
        ['REQUESTED', 'PENDING_PAYMENT'].includes(b.bookingStatus),
      )
    return bookings
  }, [data, tab])

  const confirmCancel = async () => {
    setCancelling(true)
    try {
      await bookingApi.cancel(cancelTarget.id, 'Cancelled by attendee')
      toast.success('Booking cancelled.')
      setCancelTarget(null)
      reload()
    } catch (err) {
      toast.error(err.message)
    } finally {
      setCancelling(false)
    }
  }

  if (profileLoading || loading) return <LoadingState label="Loading your bookings…" />

  if (!attendeeId) {
    return (
      <div className="mx-auto max-w-3xl px-4 py-10">
        <EmptyState
          icon={Ticket}
          title="Complete your profile first"
          description="We need your attendee details before you can book and track tickets."
          action={<Button to="/my/profile/setup">Complete profile</Button>}
        />
      </div>
    )
  }

  return (
    <div className="mx-auto max-w-5xl px-4 py-8 sm:px-6 lg:px-8">
      <h1 className="text-2xl font-bold tracking-tight text-slate-900">My bookings</h1>
      <p className="mt-1 text-sm text-slate-500">
        Track your reservations, finish payments and download tickets.
      </p>

      <div className="no-scrollbar mt-6 flex gap-2 overflow-x-auto border-b border-slate-200">
        {TABS.map((t) => (
          <button
            key={t.key}
            type="button"
            onClick={() => setTab(t.key)}
            className={`-mb-px shrink-0 border-b-2 px-3.5 py-2.5 text-sm font-medium transition ${
              tab === t.key
                ? 'border-brand-600 text-brand-700'
                : 'border-transparent text-slate-500 hover:text-slate-800'
            }`}
          >
            {t.label}
          </button>
        ))}
      </div>

      <div className="mt-6 space-y-4">
        {error ? (
          <ErrorState error={error} onRetry={reload} />
        ) : filtered.length === 0 ? (
          <EmptyState
            icon={CalendarX2}
            title="Nothing here yet"
            description="Bookings you make will show up on this page."
            action={<Button to="/events">Browse events</Button>}
          />
        ) : (
          filtered.map((booking) => (
            <BookingRow
              key={booking.id}
              booking={booking}
              event={data.events[booking.eventId]}
              onCancel={() => setCancelTarget(booking)}
            />
          ))
        )}
      </div>

      <ConfirmModal
        open={Boolean(cancelTarget)}
        onClose={() => setCancelTarget(null)}
        onConfirm={confirmCancel}
        loading={cancelling}
        title="Cancel this booking?"
        description="Your reserved tickets will be released back to the event."
        confirmLabel="Yes, cancel it"
      />
    </div>
  )
}

function BookingRow({ booking, event, onCancel }) {
  const payable = ['REQUESTED', 'PENDING_PAYMENT'].includes(booking.bookingStatus)
  const confirmed = booking.bookingStatus === 'CONFIRMED'

  return (
    <Card className="p-4 sm:p-5">
      <div className="flex flex-wrap items-start justify-between gap-4">
        <div className="min-w-0 flex-1">
          <div className="flex flex-wrap items-center gap-2">
            <Badge>{booking.bookingStatus}</Badge>
            {booking.paymentStatus && <Badge>{booking.paymentStatus}</Badge>}
            <span className="text-xs text-slate-400">
              {booking.bookingCode ?? `#${booking.id}`}
            </span>
          </div>

          <h2 className="mt-2 font-semibold text-slate-900">
            {event ? (
              <Link to={`/events/${event.id}`} className="hover:text-brand-700 transition">
                {event.title}
              </Link>
            ) : (
              `Event #${booking.eventId}`
            )}
          </h2>

          <p className="mt-1 text-sm text-slate-500">
            {event ? formatDateTime(event.startDateTime) : '—'} · {booking.totalTickets}{' '}
            {booking.totalTickets === 1 ? 'ticket' : 'tickets'}
          </p>
          <p className="mt-0.5 text-xs text-slate-400">
            Booked {formatDateTime(booking.bookedAt)}
          </p>
        </div>

        <div className="flex flex-col items-end gap-2.5">
          <p className="text-lg font-bold text-slate-900">
            {formatMoney(booking.totalAmount, booking.currency)}
          </p>
          <div className="flex gap-2">
            {payable && (
              <>
                <Button size="sm" to={`/checkout/${booking.id}`}>
                  <CreditCard className="size-3.5" aria-hidden="true" />
                  Pay now
                </Button>
                <Button size="sm" variant="ghost" onClick={onCancel}>
                  Cancel
                </Button>
              </>
            )}
            {confirmed && (
              <Button size="sm" variant="secondary" to="/my/tickets">
                <Ticket className="size-3.5" aria-hidden="true" />
                View tickets
              </Button>
            )}
          </div>
        </div>
      </div>
    </Card>
  )
}
