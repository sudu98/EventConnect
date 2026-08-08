import { useCallback, useState } from 'react'
import { Link, useNavigate, useParams } from 'react-router-dom'
import {
  ArrowLeft,
  Building2,
  CalendarDays,
  Clock,
  MapPin,
  Minus,
  Plus,
  Tag,
  Ticket,
  Users,
} from 'lucide-react'
import Badge from '@/components/ui/Badge'
import Button from '@/components/ui/Button'
import { ErrorState, LoadingState } from '@/components/ui/States'
import { bookingApi, eventApi } from '@/api'
import { useAsync } from '@/hooks/useAsync'
import { useAuth } from '@/hooks/useAuth'
import { useToast } from '@/hooks/useToast'
import { VAT_RATE } from '@/lib/constants'
import { formatDate, formatDateTime, formatMoney, formatTime, isPast } from '@/lib/format'

export default function EventDetail() {
  const { id } = useParams()
  const navigate = useNavigate()
  const toast = useToast()
  const { isAuthenticated, isAttendee, attendeeId, profileLoading } = useAuth()

  const load = useCallback(() => eventApi.getById(id), [id])
  const { data: event, loading, error, reload } = useAsync(load)

  const [quantity, setQuantity] = useState(1)
  const [booking, setBooking] = useState(false)

  if (loading) return <LoadingState label="Loading event…" />
  if (error) return <div className="mx-auto max-w-3xl px-4 py-10"><ErrorState error={error} onRetry={reload} /></div>
  if (!event) return null

  const maxQty = Math.min(10, Number(event.ticketLimit ?? 10) || 10)
  const unitPrice = Number(event.basePrice ?? 0)
  const subtotal = unitPrice * quantity
  const tax = subtotal * VAT_RATE
  const total = subtotal + tax

  const started = isPast(event.startDateTime)
  const closed = ['CANCELLED', 'COMPLETED', 'CLOSED'].includes(event.status)
  const bookable = !started && !closed

  const handleBook = async () => {
    if (!isAuthenticated) {
      navigate('/login', { state: { from: { pathname: `/events/${id}` } } })
      return
    }
    if (!isAttendee) {
      toast.error('Only attendee accounts can book tickets.')
      return
    }
    if (!attendeeId) {
      toast.info('Complete your attendee profile first — it takes a minute.')
      navigate('/my/profile/setup', { state: { redirectTo: `/events/${id}` } })
      return
    }

    setBooking(true)
    try {
      const created = await bookingApi.create({
        eventId: Number(id),
        attendeeId,
        quantity,
        currency: 'NPR',
      })
      navigate(`/checkout/${created.id}`)
    } catch (err) {
      toast.error(err.message)
    } finally {
      setBooking(false)
    }
  }

  return (
    <div className="mx-auto max-w-6xl px-4 py-8 sm:px-6 lg:px-8">
      <Link
        to="/events"
        className="mb-5 inline-flex items-center gap-1.5 text-sm font-medium text-slate-500 transition hover:text-slate-900"
      >
        <ArrowLeft className="size-4" aria-hidden="true" />
        Back to events
      </Link>

      <div className="grid gap-8 lg:grid-cols-3">
        {/* Main */}
        <div className="lg:col-span-2">
          <div className="aspect-16/9 overflow-hidden rounded-xl bg-slate-100 ring-1 ring-slate-200">
            {event.bannerImageUrl ? (
              <img
                src={event.bannerImageUrl}
                alt={event.title}
                className="size-full object-cover"
              />
            ) : (
              <div className="from-brand-100 grid size-full place-items-center bg-gradient-to-br to-slate-100">
                <Ticket className="text-brand-300 size-12" aria-hidden="true" />
              </div>
            )}
          </div>

          <div className="mt-6 flex flex-wrap items-center gap-2">
            {event.status && <Badge>{event.status}</Badge>}
            {event.categoryName && (
              <span className="inline-flex items-center gap-1.5 rounded-full bg-slate-100 px-2.5 py-0.5 text-xs font-medium text-slate-600">
                <Tag className="size-3" aria-hidden="true" />
                {event.categoryName}
              </span>
            )}
          </div>

          <h1 className="mt-3 text-2xl font-bold tracking-tight text-slate-900 sm:text-3xl">
            {event.title}
          </h1>

          <dl className="mt-6 grid gap-4 sm:grid-cols-2">
            <Detail icon={CalendarDays} label="Starts">
              {formatDateTime(event.startDateTime)}
            </Detail>
            <Detail icon={Clock} label="Ends">
              {formatDateTime(event.endDateTime)}
            </Detail>
            <Detail icon={MapPin} label="Venue">
              {event.venueName ?? 'To be announced'}
              {event.venueAddress && (
                <span className="block text-slate-500">{event.venueAddress}</span>
              )}
            </Detail>
            <Detail icon={Building2} label="Organizer">
              {event.organizerBusinessName ?? '—'}
            </Detail>
            {event.ticketLimit != null && (
              <Detail icon={Users} label="Ticket limit">
                {event.ticketLimit} tickets
              </Detail>
            )}
          </dl>

          <section className="mt-8 border-t border-slate-200 pt-6">
            <h2 className="font-semibold text-slate-900">About this event</h2>
            <p className="mt-2 leading-relaxed whitespace-pre-wrap text-slate-600">
              {event.description}
            </p>
          </section>
        </div>

        {/* Booking panel */}
        <aside className="lg:col-span-1">
          <div className="sticky top-22 rounded-xl bg-white p-5 ring-1 ring-slate-200">
            <p className="text-sm text-slate-500">Ticket price</p>
            <p className="mt-0.5 text-3xl font-bold tracking-tight text-slate-900">
              {formatMoney(unitPrice)}
            </p>
            <p className="mt-1 text-xs text-slate-500">
              {formatDate(event.startDateTime)} · {formatTime(event.startDateTime)}
            </p>

            {bookable ? (
              <>
                <div className="mt-5">
                  <span className="block text-sm font-medium text-slate-700">Quantity</span>
                  <div className="mt-2 flex items-center gap-3">
                    <button
                      type="button"
                      onClick={() => setQuantity((q) => Math.max(1, q - 1))}
                      disabled={quantity <= 1}
                      className="grid size-9 place-items-center rounded-lg ring-1 ring-slate-300 transition hover:bg-slate-50 disabled:opacity-40"
                      aria-label="Decrease quantity"
                    >
                      <Minus className="size-4" />
                    </button>
                    <span
                      className="w-10 text-center text-lg font-semibold text-slate-900"
                      aria-live="polite"
                    >
                      {quantity}
                    </span>
                    <button
                      type="button"
                      onClick={() => setQuantity((q) => Math.min(maxQty, q + 1))}
                      disabled={quantity >= maxQty}
                      className="grid size-9 place-items-center rounded-lg ring-1 ring-slate-300 transition hover:bg-slate-50 disabled:opacity-40"
                      aria-label="Increase quantity"
                    >
                      <Plus className="size-4" />
                    </button>
                    <span className="text-xs text-slate-400">max {maxQty}</span>
                  </div>
                </div>

                <dl className="mt-5 space-y-2 border-t border-slate-100 pt-4 text-sm">
                  <Row label={`Subtotal (${quantity} × ${formatMoney(unitPrice)})`}>
                    {formatMoney(subtotal)}
                  </Row>
                  <Row label={`VAT (${Math.round(VAT_RATE * 100)}%)`}>{formatMoney(tax)}</Row>
                  <div className="flex justify-between border-t border-slate-100 pt-2 text-base font-semibold text-slate-900">
                    <dt>Total</dt>
                    <dd>{formatMoney(total)}</dd>
                  </div>
                </dl>

                <Button
                  className="mt-5 w-full"
                  size="lg"
                  onClick={handleBook}
                  loading={booking || profileLoading}
                >
                  {isAuthenticated ? 'Book now' : 'Sign in to book'}
                </Button>
                <p className="mt-2.5 text-center text-xs text-slate-400">
                  Secure payment via eSewa · VAT calculated by the server at checkout
                </p>
              </>
            ) : (
              <div className="mt-5 rounded-lg bg-slate-50 p-4 text-center">
                <p className="text-sm font-medium text-slate-700">
                  {closed ? 'Booking closed' : 'This event has already started'}
                </p>
                <p className="mt-1 text-xs text-slate-500">
                  Browse other events happening near you.
                </p>
                <Button to="/events" variant="secondary" size="sm" className="mt-3">
                  Find events
                </Button>
              </div>
            )}
          </div>
        </aside>
      </div>
    </div>
  )
}

function Detail({ icon: Icon, label, children }) {
  return (
    <div className="flex gap-3">
      <span className="bg-brand-50 grid size-9 shrink-0 place-items-center rounded-lg">
        <Icon className="text-brand-600 size-4.5" aria-hidden="true" />
      </span>
      <div className="min-w-0">
        <dt className="text-xs font-medium tracking-wide text-slate-400 uppercase">{label}</dt>
        <dd className="text-sm font-medium text-slate-800">{children}</dd>
      </div>
    </div>
  )
}

function Row({ label, children }) {
  return (
    <div className="flex justify-between text-slate-600">
      <dt>{label}</dt>
      <dd className="font-medium text-slate-800">{children}</dd>
    </div>
  )
}
