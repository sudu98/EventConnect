import { useMemo, useState } from 'react'
import { Inbox } from 'lucide-react'
import { PageHeader } from '@/layouts/DashboardLayout'
import Badge from '@/components/ui/Badge'
import Card from '@/components/ui/Card'
import { Select } from '@/components/ui/Field'
import { EmptyState, ErrorState, LoadingState } from '@/components/ui/States'
import { Pagination, TableWrap, Td, Th } from '@/components/ui/Table'
import StatCard from '@/components/StatCard'
import { useAuth } from '@/hooks/useAuth'
import { useOrganizerData } from '@/hooks/useOrganizerData'
import { BOOKING_STATUS } from '@/lib/constants'
import { formatDateTime, formatMoney } from '@/lib/format'

const PER_PAGE = 15

export default function OrganizerBookings() {
  const { organizerId } = useAuth()
  const { events, bookings, loading, error, reload } = useOrganizerData(organizerId)
  const [eventFilter, setEventFilter] = useState('')
  const [statusFilter, setStatusFilter] = useState('')
  const [page, setPage] = useState(0)

  const eventsById = useMemo(
    () => Object.fromEntries(events.map((e) => [e.id, e])),
    [events],
  )

  const filtered = useMemo(() => {
    let rows = bookings
    if (eventFilter) rows = rows.filter((b) => String(b.eventId) === eventFilter)
    if (statusFilter) rows = rows.filter((b) => b.bookingStatus === statusFilter)
    return [...rows].sort((a, b) => new Date(b.bookedAt ?? 0) - new Date(a.bookedAt ?? 0))
  }, [bookings, eventFilter, statusFilter])

  const totals = useMemo(() => {
    const confirmed = filtered.filter((b) => b.bookingStatus === 'CONFIRMED')
    return {
      count: filtered.length,
      tickets: confirmed.reduce((s, b) => s + (b.totalTickets ?? 0), 0),
      revenue: confirmed.reduce((s, b) => s + Number(b.totalAmount ?? 0), 0),
    }
  }, [filtered])

  const totalPages = Math.max(1, Math.ceil(filtered.length / PER_PAGE))
  const visible = filtered.slice(page * PER_PAGE, page * PER_PAGE + PER_PAGE)

  if (loading) return <LoadingState label="Loading bookings…" />

  return (
    <>
      <PageHeader
        title="Bookings"
        description="Every reservation made against your events."
      />

      <div className="grid gap-4 sm:grid-cols-3">
        <StatCard label="Bookings" value={totals.count} />
        <StatCard label="Tickets sold" value={totals.tickets} tone="green" />
        <StatCard label="Revenue" value={formatMoney(totals.revenue)} tone="green" />
      </div>

      <div className="mt-5 grid gap-3 sm:grid-cols-2 lg:max-w-xl">
        <Select
          label="Event"
          placeholder="All events"
          value={eventFilter}
          onChange={(e) => {
            setEventFilter(e.target.value)
            setPage(0)
          }}
          options={events.map((e) => ({ value: String(e.id), label: e.title }))}
        />
        <Select
          label="Status"
          placeholder="Any status"
          value={statusFilter}
          onChange={(e) => {
            setStatusFilter(e.target.value)
            setPage(0)
          }}
          options={BOOKING_STATUS}
        />
      </div>

      <div className="mt-5">
        {error ? (
          <ErrorState error={error} onRetry={reload} />
        ) : visible.length === 0 ? (
          <EmptyState
            icon={Inbox}
            title="No bookings to show"
            description="Bookings appear here as soon as attendees reserve tickets for your events."
          />
        ) : (
          <Card className="overflow-hidden">
            <TableWrap>
              <thead>
                <tr>
                  <Th>Booking</Th>
                  <Th>Event</Th>
                  <Th>Tickets</Th>
                  <Th>Amount</Th>
                  <Th>Payment</Th>
                  <Th>Status</Th>
                  <Th>Booked</Th>
                </tr>
              </thead>
              <tbody>
                {visible.map((b) => (
                  <tr key={b.id} className="hover:bg-slate-50">
                    <Td className="font-mono text-xs">{b.bookingCode ?? `#${b.id}`}</Td>
                    <Td className="max-w-56 truncate">
                      {eventsById[b.eventId]?.title ?? `Event #${b.eventId}`}
                    </Td>
                    <Td className="font-medium">{b.totalTickets}</Td>
                    <Td className="whitespace-nowrap">{formatMoney(b.totalAmount, b.currency)}</Td>
                    <Td>{b.paymentStatus ? <Badge>{b.paymentStatus}</Badge> : '—'}</Td>
                    <Td>
                      <Badge>{b.bookingStatus}</Badge>
                    </Td>
                    <Td className="text-xs whitespace-nowrap">{formatDateTime(b.bookedAt)}</Td>
                  </tr>
                ))}
              </tbody>
            </TableWrap>
            <Pagination
              page={page}
              totalPages={totalPages}
              totalElements={filtered.length}
              onChange={setPage}
            />
          </Card>
        )}
      </div>
    </>
  )
}
