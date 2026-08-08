import { useCallback, useState } from 'react'
import { Link, useNavigate, useParams } from 'react-router-dom'
import { ArrowLeft, ExternalLink, ShieldCheck, Smartphone, Wallet } from 'lucide-react'
import Badge from '@/components/ui/Badge'
import Button from '@/components/ui/Button'
import Card, { CardBody, CardHeader } from '@/components/ui/Card'
import { ErrorState, LoadingState } from '@/components/ui/States'
import { ConfirmModal } from '@/components/ui/Modal'
import { bookingApi, eventApi, paymentApi } from '@/api'
import { useAsync } from '@/hooks/useAsync'
import { useToast } from '@/hooks/useToast'
import { formatDateTime, formatMoney } from '@/lib/format'

/** Remembered so /payment/result can poll the right transaction after eSewa redirects back. */
export const PENDING_PAYMENT_KEY = 'ec.pendingPayment'

export default function Checkout() {
  const { bookingId } = useParams()
  const navigate = useNavigate()
  const toast = useToast()

  const load = useCallback(async () => {
    const booking = await bookingApi.getById(bookingId)
    const event = booking?.eventId ? await eventApi.getById(booking.eventId).catch(() => null) : null
    return { booking, event }
  }, [bookingId])

  const { data, loading, error, reload } = useAsync(load)
  const [paying, setPaying] = useState(false)
  const [cancelOpen, setCancelOpen] = useState(false)
  const [cancelling, setCancelling] = useState(false)

  if (loading) return <LoadingState label="Loading your booking…" />
  if (error)
    return (
      <div className="mx-auto max-w-3xl px-4 py-10">
        <ErrorState error={error} onRetry={reload} />
      </div>
    )

  const { booking, event } = data
  const alreadyPaid = booking.paymentStatus === 'SUCCESS' || booking.bookingStatus === 'CONFIRMED'
  const cancelled = ['CANCELLED', 'REJECTED', 'EXPIRED'].includes(booking.bookingStatus)

  const payWithEsewa = async () => {
    setPaying(true)
    try {
      const payment = await paymentApi.initiateEsewa(booking.id, 'WALLET')
      if (!payment?.deeplink) {
        toast.error('eSewa did not return a payment link. Please try again.')
        return
      }
      localStorage.setItem(
        PENDING_PAYMENT_KEY,
        JSON.stringify({
          bookingId: booking.id,
          esewaBookingId: payment.esewaBookingId,
          paymentId: payment.id,
        }),
      )
      // Full navigation — eSewa's checkout will redirect back to /payment/result.
      window.location.href = payment.deeplink
    } catch (err) {
      toast.error(err.message)
      setPaying(false)
    }
  }

  const payWithKhalti = async () => {
    setPaying(true)
    try {
      const payment = await paymentApi.initiateKhalti(booking.id, 'WALLET')
      if (!payment?.deeplink) {
        toast.error('Khalti did not return a payment link. Please try again.')
        return
      }
      // pidx is what /payment/result verifies with; Khalti also echoes it in
      // the redirect, but storing it means a stripped query string still works.
      localStorage.setItem(
        PENDING_PAYMENT_KEY,
        JSON.stringify({
          bookingId: booking.id,
          khaltiPidx: payment.khaltiPidx,
          paymentId: payment.id,
        }),
      )
      // Full navigation — Khalti's checkout redirects back to /payment/result.
      window.location.href = payment.deeplink
    } catch (err) {
      toast.error(err.message)
      setPaying(false)
    }
  }

  const cancelBooking = async () => {
    setCancelling(true)
    try {
      await bookingApi.cancel(booking.id, 'Cancelled by attendee before payment')
      toast.success('Booking cancelled.')
      navigate('/my/bookings')
    } catch (err) {
      toast.error(err.message)
    } finally {
      setCancelling(false)
      setCancelOpen(false)
    }
  }

  return (
    <div className="mx-auto max-w-4xl px-4 py-8 sm:px-6 lg:px-8">
      <Link
        to="/my/bookings"
        className="mb-5 inline-flex items-center gap-1.5 text-sm font-medium text-slate-500 transition hover:text-slate-900"
      >
        <ArrowLeft className="size-4" aria-hidden="true" />
        Back to my bookings
      </Link>

      <h1 className="text-2xl font-bold tracking-tight text-slate-900">Checkout</h1>
      <p className="mt-1 text-sm text-slate-500">
        Booking <span className="font-medium text-slate-700">{booking.bookingCode ?? booking.id}</span>
      </p>

      <div className="mt-6 grid gap-6 lg:grid-cols-5">
        {/* Summary */}
        <div className="lg:col-span-3">
          <Card>
            <CardHeader
              title={event?.title ?? `Event #${booking.eventId}`}
              description={event ? formatDateTime(event.startDateTime) : undefined}
              action={<Badge>{booking.bookingStatus}</Badge>}
            />
            <CardBody className="space-y-4">
              {event?.venueName && (
                <p className="text-sm text-slate-600">
                  {event.venueName}
                  {event.venueAddress && (
                    <span className="block text-slate-400">{event.venueAddress}</span>
                  )}
                </p>
              )}

              <dl className="space-y-2 border-t border-slate-100 pt-4 text-sm">
                <Row label="Tickets">{booking.totalTickets}</Row>
                <Row label="Subtotal">{formatMoney(booking.subtotalAmount, booking.currency)}</Row>
                <Row label="VAT">{formatMoney(booking.taxAmount, booking.currency)}</Row>
                <div className="flex justify-between border-t border-slate-100 pt-2 text-base font-semibold text-slate-900">
                  <dt>Total payable</dt>
                  <dd>{formatMoney(booking.totalAmount, booking.currency)}</dd>
                </div>
              </dl>

              {booking.items?.length > 0 && (
                <div className="rounded-lg bg-slate-50 p-3">
                  <p className="text-xs font-medium tracking-wide text-slate-400 uppercase">
                    Line items
                  </p>
                  <ul className="mt-2 space-y-1 text-sm text-slate-600">
                    {booking.items.map((item) => (
                      <li key={item.id} className="flex justify-between">
                        <span>
                          {item.quantity} × {formatMoney(item.unitPrice, booking.currency)}
                        </span>
                        <span className="font-medium text-slate-800">
                          {formatMoney(item.lineTotal, booking.currency)}
                        </span>
                      </li>
                    ))}
                  </ul>
                </div>
              )}
            </CardBody>
          </Card>
        </div>

        {/* Payment */}
        <div className="lg:col-span-2">
          <Card className="sticky top-22">
            <CardHeader title="Payment" description="Choose how you would like to pay." />
            <CardBody className="space-y-4">
              {alreadyPaid ? (
                <div className="rounded-lg bg-emerald-50 p-4 text-center ring-1 ring-emerald-100">
                  <p className="text-sm font-medium text-emerald-800">
                    This booking is already paid.
                  </p>
                  <Button to="/my/tickets" size="sm" className="mt-3">
                    View my tickets
                  </Button>
                </div>
              ) : cancelled ? (
                <div className="rounded-lg bg-slate-50 p-4 text-center">
                  <p className="text-sm font-medium text-slate-700">
                    This booking is {booking.bookingStatus.toLowerCase()} and can no longer be paid.
                  </p>
                  <Button to="/events" variant="secondary" size="sm" className="mt-3">
                    Browse events
                  </Button>
                </div>
              ) : (
                <>
                  <div className="border-brand-300 bg-brand-50 flex items-center gap-3 rounded-lg border p-3.5">
                    <span className="grid size-10 shrink-0 place-items-center rounded-lg bg-emerald-500">
                      <Wallet className="size-5 text-white" aria-hidden="true" />
                    </span>
                    <div>
                      <p className="text-sm font-semibold text-slate-900">eSewa Wallet</p>
                      <p className="text-xs text-slate-500">Nepal's most used digital wallet</p>
                    </div>
                  </div>

                  <Button size="lg" className="w-full" onClick={payWithEsewa} loading={paying}>
                    Pay {formatMoney(booking.totalAmount, booking.currency)} with eSewa
                    <ExternalLink className="size-4" aria-hidden="true" />
                  </Button>

                  <div className="flex items-center gap-3">
                    <span className="h-px flex-1 bg-slate-200" />
                    <span className="text-xs font-medium text-slate-400">or</span>
                    <span className="h-px flex-1 bg-slate-200" />
                  </div>

                  <div className="flex items-center gap-3 rounded-lg border border-purple-200 bg-purple-50 p-3.5">
                    <span className="grid size-10 shrink-0 place-items-center rounded-lg bg-purple-600">
                      <Wallet className="size-5 text-white" aria-hidden="true" />
                    </span>
                    <div>
                      <p className="text-sm font-semibold text-slate-900">Khalti</p>
                      <p className="text-xs text-slate-500">Wallet, bank, cards and mobile banking</p>
                    </div>
                  </div>

                  <Button
                    size="lg"
                    variant="secondary"
                    className="w-full"
                    onClick={payWithKhalti}
                    loading={paying}
                  >
                    Pay {formatMoney(booking.totalAmount, booking.currency)} with Khalti
                    <ExternalLink className="size-4" aria-hidden="true" />
                  </Button>

                  <ul className="space-y-2 text-xs text-slate-500">
                    <li className="flex gap-2">
                      <Smartphone className="mt-0.5 size-3.5 shrink-0" aria-hidden="true" />
                      You will be redirected to the gateway to authorise the payment.
                    </li>
                    <li className="flex gap-2">
                      <ShieldCheck className="mt-0.5 size-3.5 shrink-0" aria-hidden="true" />
                      Your ticket and QR code are emailed the moment payment clears.
                    </li>
                  </ul>

                  <button
                    type="button"
                    onClick={() => setCancelOpen(true)}
                    className="w-full pt-1 text-center text-xs font-medium text-slate-400 transition hover:text-red-600"
                  >
                    Cancel this booking
                  </button>
                </>
              )}
            </CardBody>
          </Card>
        </div>
      </div>

      <ConfirmModal
        open={cancelOpen}
        onClose={() => setCancelOpen(false)}
        onConfirm={cancelBooking}
        loading={cancelling}
        title="Cancel this booking?"
        description="Your reserved tickets will be released back to the event."
        confirmLabel="Yes, cancel it"
      />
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
