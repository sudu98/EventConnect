import { useCallback, useMemo, useState } from 'react'
import { CalendarX2, Search } from 'lucide-react'
import { PageHeader } from '@/layouts/DashboardLayout'
import Badge from '@/components/ui/Badge'
import Button from '@/components/ui/Button'
import Card from '@/components/ui/Card'
import StatCard from '@/components/StatCard'
import { ConfirmModal } from '@/components/ui/Modal'
import { Textarea } from '@/components/ui/Field'
import { EmptyState, ErrorState, LoadingState } from '@/components/ui/States'
import { Pagination, TableWrap, Td, Th } from '@/components/ui/Table'
import { adminBookingApi } from '@/api'
import { useAsync } from '@/hooks/useAsync'
import { useToast } from '@/hooks/useToast'
import { BOOKING_STATUS } from '@/lib/constants'
import { formatDateTime, formatMoney, titleCase } from '@/lib/format'

/** Cancelling these would be meaningless — they are already terminal. */
const UNCANCELLABLE = ['CANCELLED', 'REJECTED', 'EXPIRED']

export default function AdminBookings() {
  const toast = useToast()
  const [page, setPage] = useState(0)
  const [query, setQuery] = useState('')
  const [statusFilter, setStatusFilter] = useState('')
  const [target, setTarget] = useState(null)
  const [reason, setReason] = useState('')
  const [cancelling, setCancelling] = useState(false)

  const load = useCallback(() => adminBookingApi.list(page, 20), [page])
  const { data, loading, error, reload } = useAsync(load)

  const rows = useMemo(() => {
    let list = data?.content ?? []
    if (statusFilter) list = list.filter((b) => b.bookingStatus === statusFilter)
    if (query.trim()) {
      const q = query.toLowerCase()
      list = list.filter((b) =>
        `${b.bookingCode} ${b.id} ${b.eventId} ${b.attendeeId}`.toLowerCase().includes(q),
      )
    }
    return list
  }, [data, statusFilter, query])

  const totals = useMemo(() => {
    const all = data?.content ?? []
    return {
      confirmed: all.filter((b) => b.bookingStatus === 'CONFIRMED').length,
      cancelled: all.filter((b) => b.bookingStatus === 'CANCELLED').length,
      value: all
        .filter((b) => b.bookingStatus === 'CONFIRMED')
        .reduce((s, b) => s + Number(b.totalAmount ?? 0), 0),
    }
  }, [data])

  const closeDialog = () => {
    setTarget(null)
    setReason('')
  }

  const confirmCancel = async () => {
    // The backend rejects a blank reason; catch it before the round trip.
    if (!reason.trim()) {
      toast.error('A cancellation reason is required.')
      return
    }
    setCancelling(true)
    try {
      await adminBookingApi.cancel(target.id, reason.trim())
      toast.success(`Booking ${target.bookingCode ?? target.id} cancelled.`)
      closeDialog()
      reload()
    } catch (err) {
      toast.error(err.message)
    } finally {
      setCancelling(false)
    }
  }

  if (loading) return <LoadingState label="Loading bookings…" />

  return (
    <>
      <PageHeader
        title="Bookings"
        description="Every booking on the platform. Cancelling here also voids the attendee's unused tickets."
      />

      <div className="grid gap-4 sm:grid-cols-3">
        <StatCard label="Confirmed (this page)" value={totals.confirmed} tone="green" />
        <StatCard label="Cancelled (this page)" value={totals.cancelled} tone="slate" />
        <StatCard label="Confirmed value" value={formatMoney(totals.value)} tone="green" />
      </div>

      <div className="mt-5 mb-5 flex flex-wrap gap-3">
        <div className="relative min-w-56 flex-1">
          <Search
            className="pointer-events-none absolute top-1/2 left-3 size-4.5 -translate-y-1/2 text-slate-400"
            aria-hidden="true"
          />
          <input
            value={query}
            onChange={(e) => setQuery(e.target.value)}
            placeholder="Search by booking code, booking, event or attendee id…"
            aria-label="Search bookings"
            className="focus:border-brand-500 focus:ring-brand-100 h-10 w-full rounded-lg border border-slate-300 pr-3 pl-10 text-sm focus:ring-2"
          />
        </div>
        <select
          value={statusFilter}
          onChange={(e) => setStatusFilter(e.target.value)}
          aria-label="Filter by booking status"
          className="h-10 rounded-lg border border-slate-300 bg-white px-3 text-sm text-slate-700"
        >
          <option value="">All statuses</option>
          {BOOKING_STATUS.map((s) => (
            <option key={s} value={s}>
              {titleCase(s)}
            </option>
          ))}
        </select>
      </div>

      {error ? (
        <ErrorState error={error} onRetry={reload} />
      ) : rows.length === 0 ? (
        <EmptyState
          icon={CalendarX2}
          title="No bookings found"
          description="Bookings appear here as soon as attendees start reserving tickets."
        />
      ) : (
        <Card className="overflow-hidden">
          <TableWrap>
            <thead>
              <tr>
                <Th>Booking</Th>
                <Th>Event</Th>
                <Th>Tickets</Th>
                <Th>Total</Th>
                <Th>Booked</Th>
                <Th>Status</Th>
                <Th>Payment</Th>
                <Th className="text-right">Action</Th>
              </tr>
            </thead>
            <tbody>
              {rows.map((b) => (
                <tr key={b.id} className="hover:bg-slate-50">
                  <Td className="font-medium">
                    {b.bookingCode ?? `#${b.id}`}
                    <span className="block font-mono text-xs text-slate-400">#{b.id}</span>
                  </Td>
                  <Td>#{b.eventId}</Td>
                  <Td>{b.totalTickets ?? '—'}</Td>
                  <Td className="whitespace-nowrap">{formatMoney(b.totalAmount)}</Td>
                  <Td className="text-xs whitespace-nowrap">{formatDateTime(b.bookedAt)}</Td>
                  <Td>
                    <Badge>{b.bookingStatus}</Badge>
                    {b.cancelReason && (
                      <span className="mt-1 block max-w-40 truncate text-xs text-slate-400">
                        {b.cancelReason}
                      </span>
                    )}
                  </Td>
                  <Td>{b.paymentStatus ? <Badge>{b.paymentStatus}</Badge> : '—'}</Td>
                  <Td className="text-right">
                    <Button
                      variant="danger"
                      size="sm"
                      disabled={UNCANCELLABLE.includes(b.bookingStatus)}
                      onClick={() => setTarget(b)}
                    >
                      Cancel
                    </Button>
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

      <ConfirmModal
        open={Boolean(target)}
        onClose={closeDialog}
        onConfirm={confirmCancel}
        title={`Cancel booking ${target?.bookingCode ?? target?.id ?? ''}`}
        description="The attendee is notified, and any ticket that has not been checked in is voided."
        confirmLabel="Cancel booking"
        loading={cancelling}
      >
        <Textarea
          label="Reason"
          value={reason}
          onChange={(e) => setReason(e.target.value)}
          placeholder="Why is this booking being cancelled?"
          rows={3}
          required
          hint="Shown to the attendee and stored against the booking."
        />
      </ConfirmModal>
    </>
  )
}
