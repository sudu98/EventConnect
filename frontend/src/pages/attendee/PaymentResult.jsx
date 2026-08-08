import { useEffect, useRef, useState } from 'react'
import { useSearchParams } from 'react-router-dom'
import { CheckCircle2, Clock, RefreshCw, Ticket, XCircle } from 'lucide-react'
import Button from '@/components/ui/Button'
import Card, { CardBody } from '@/components/ui/Card'
import { Spinner } from '@/components/ui/States'
import { PENDING_PAYMENT_KEY } from './Checkout'
import { paymentApi } from '@/api'
import { formatMoney } from '@/lib/format'

const POLL_INTERVAL = 3000
const MAX_POLLS = 10

/**
 * Landing page for eSewa's redirect_url. eSewa's server-to-server callback is
 * what actually confirms the booking, so this page polls the status endpoint
 * until the backend has processed that callback.
 */
export default function PaymentResult() {
  const [params] = useSearchParams()

  // Khalti appends ?pidx=... to the return URL. It also sends a `status`, but
  // that is attacker-editable, so it is deliberately ignored here — the backend
  // re-checks with Khalti's lookup API and only it may confirm the booking.
  const khaltiPidx = params.get('pidx') ?? readPending()?.khaltiPidx ?? null

  // eSewa may append its own status/booking id; fall back to what checkout stored.
  const esewaBookingId =
    params.get('booking_id') ??
    params.get('bookingId') ??
    readPending()?.esewaBookingId ??
    null

  // With no transaction to resolve there is nothing to confirm — start resolved.
  const [state, setState] = useState(khaltiPidx || esewaBookingId ? 'checking' : 'unknown')
  const [payment, setPayment] = useState(null)
  const [attempts, setAttempts] = useState(0)
  const timer = useRef(null)

  // Khalti resolves in a single call: there is no callback to wait for, so one
  // verify settles it rather than the polling loop eSewa needs.
  useEffect(() => {
    if (!khaltiPidx) return
    let cancelled = false

    paymentApi
      .verifyKhalti(khaltiPidx)
      .then((res) => {
        if (cancelled) return
        setPayment(res)
        if (res?.paymentStatus === 'SUCCESS') {
          setState('success')
          localStorage.removeItem(PENDING_PAYMENT_KEY)
        } else if (['FAILED', 'CANCELED', 'REVERTED'].includes(res?.paymentStatus)) {
          setState('failed')
          localStorage.removeItem(PENDING_PAYMENT_KEY)
        } else {
          setState('unknown')
        }
      })
      .catch(() => {
        if (!cancelled) setState('failed')
      })

    return () => {
      cancelled = true
    }
  }, [khaltiPidx])

  useEffect(() => {
    // Khalti owns the effect above; only eSewa needs the polling loop.
    if (!esewaBookingId || khaltiPidx) return

    let polls = 0
    let cancelled = false

    const check = async () => {
      polls += 1
      setAttempts(polls)
      try {
        const res = await paymentApi.checkStatus(esewaBookingId)
        if (cancelled) return
        setPayment(res)

        if (res?.paymentStatus === 'SUCCESS') {
          setState('success')
          localStorage.removeItem(PENDING_PAYMENT_KEY)
          return
        }
        if (['FAILED', 'CANCELED', 'REVERTED'].includes(res?.paymentStatus)) {
          setState('failed')
          localStorage.removeItem(PENDING_PAYMENT_KEY)
          return
        }
      } catch {
        // Keep polling — the callback may simply not have landed yet.
      }

      if (cancelled) return
      if (polls >= MAX_POLLS) {
        setState('unknown')
        return
      }
      timer.current = setTimeout(check, POLL_INTERVAL)
    }

    check()
    return () => {
      cancelled = true
      clearTimeout(timer.current)
    }
  }, [esewaBookingId, khaltiPidx])

  const view = VIEWS[state]

  return (
    <div className="mx-auto grid min-h-[70vh] max-w-lg place-items-center px-4 py-10">
      <Card className="w-full text-center">
        <CardBody className="py-10">
          {state === 'checking' ? (
            <>
              <Spinner className="mx-auto size-9" />
              <h1 className="mt-5 text-xl font-bold text-slate-900">Confirming your payment…</h1>
              <p className="mt-2 text-sm text-slate-500">
                {khaltiPidx
                  ? 'Checking the transaction with Khalti. This usually takes a moment.'
                  : 'Waiting for eSewa to confirm the transaction. This usually takes a few seconds.'}
              </p>
              {/* Only the eSewa path polls, so only it has attempts to report. */}
              {!khaltiPidx && (
                <p className="mt-3 text-xs text-slate-400">
                  Attempt {attempts} of {MAX_POLLS}
                </p>
              )}
            </>
          ) : (
            <>
              <span className={`mx-auto grid size-14 place-items-center rounded-full ${view.bg}`}>
                <view.icon className={`size-7 ${view.fg}`} aria-hidden="true" />
              </span>
              <h1 className="mt-5 text-xl font-bold text-slate-900">{view.title}</h1>
              <p className="mx-auto mt-2 max-w-sm text-sm text-slate-500">{view.body}</p>

              {payment && (
                <dl className="mx-auto mt-6 max-w-xs space-y-2 rounded-lg bg-slate-50 p-4 text-left text-sm">
                  {payment.amount != null && (
                    <Row label="Amount">{formatMoney(payment.amount)}</Row>
                  )}
                  {payment.referenceCode && <Row label="Reference">{payment.referenceCode}</Row>}
                  {payment.paymentStatus && <Row label="Status">{payment.paymentStatus}</Row>}
                  {payment.ticket?.ticketNumber && (
                    <Row label="Ticket">{payment.ticket.ticketNumber}</Row>
                  )}
                </dl>
              )}

              <div className="mt-7 flex flex-wrap justify-center gap-2.5">
                {state === 'success' ? (
                  <>
                    <Button to="/my/tickets">
                      <Ticket className="size-4" aria-hidden="true" />
                      View my ticket
                    </Button>
                    <Button to="/events" variant="secondary">
                      Browse more events
                    </Button>
                  </>
                ) : (
                  <>
                    <Button to="/my/bookings">Go to my bookings</Button>
                    <Button
                      variant="secondary"
                      onClick={() => window.location.reload()}
                      aria-label="Check payment status again"
                    >
                      <RefreshCw className="size-4" aria-hidden="true" />
                      Check again
                    </Button>
                  </>
                )}
              </div>
            </>
          )}
        </CardBody>
      </Card>
    </div>
  )
}

const VIEWS = {
  success: {
    icon: CheckCircle2,
    bg: 'bg-emerald-50',
    fg: 'text-emerald-600',
    title: 'Payment successful',
    body: 'Your booking is confirmed. Your ticket with its QR code has been emailed to you.',
  },
  failed: {
    icon: XCircle,
    bg: 'bg-red-50',
    fg: 'text-red-600',
    title: 'Payment did not go through',
    body: 'No money has been taken. You can retry the payment from your bookings page.',
  },
  unknown: {
    icon: Clock,
    bg: 'bg-amber-50',
    fg: 'text-amber-600',
    title: 'Still processing',
    body: "eSewa has not confirmed this transaction yet. Check your bookings in a minute — if it stays pending, contact support with your booking code.",
  },
  checking: { icon: Clock, bg: '', fg: '', title: '', body: '' },
}

function readPending() {
  try {
    return JSON.parse(localStorage.getItem(PENDING_PAYMENT_KEY) ?? 'null')
  } catch {
    return null
  }
}

function Row({ label, children }) {
  return (
    <div className="flex justify-between gap-3">
      <dt className="text-slate-500">{label}</dt>
      <dd className="truncate font-medium text-slate-800">{children}</dd>
    </div>
  )
}
