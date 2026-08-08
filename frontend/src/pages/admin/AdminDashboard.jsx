import { useCallback, useMemo } from 'react'
import { Link } from 'react-router-dom'
import {
  Building2,
  CalendarDays,
  CreditCard,
  Shapes,
  TrendingUp,
  UserCog,
  Users,
} from 'lucide-react'
import { PageHeader } from '@/layouts/DashboardLayout'
import Badge from '@/components/ui/Badge'
import Button from '@/components/ui/Button'
import Card, { CardHeader } from '@/components/ui/Card'
import StatCard from '@/components/StatCard'
import { ErrorState } from '@/components/ui/States'
import { TableWrap, Td, Th } from '@/components/ui/Table'
import { adminBookingApi, categoryApi, eventApi, organizerApi, userApi, venueApi } from '@/api'
import { useAsync } from '@/hooks/useAsync'
import { formatDateTime, formatMoney } from '@/lib/format'

export default function AdminDashboard() {
  const load = useCallback(async () => {
    const [users, organizers, events, categories, venues, bookings] = await Promise.all([
      userApi.list(0, 100),
      organizerApi.list(0, 100),
      eventApi.list(0, 50),
      categoryApi.list(0, 100),
      venueApi.list(0, 100),
      // GET /bookings is attendee/organizer-only — admins must use /admin/bookings.
      adminBookingApi.list(0, 100),
    ])
    return { users, organizers, events, categories, venues, bookings }
  }, [])

  const { data, loading, error, reload } = useAsync(load)

  const revenue = useMemo(
    () =>
      (data?.bookings.content ?? [])
        .filter((b) => b.bookingStatus === 'CONFIRMED')
        .reduce((sum, b) => sum + Number(b.totalAmount ?? 0), 0),
    [data],
  )

  const pendingOrganizers = useMemo(
    () => (data?.organizers.content ?? []).filter((o) => o.organizerStatus !== 'ACTIVE'),
    [data],
  )

  const recentBookings = useMemo(
    () =>
      [...(data?.bookings.content ?? [])]
        .sort((a, b) => new Date(b.bookedAt ?? 0) - new Date(a.bookedAt ?? 0))
        .slice(0, 6),
    [data],
  )

  if (error) return <ErrorState error={error} onRetry={reload} />

  return (
    <>
      <PageHeader
        title="Platform overview"
        description="Everything happening across EventConnect."
      />

      <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
        <StatCard
          icon={Users}
          label="Users"
          value={data?.users.totalElements ?? 0}
          loading={loading}
        />
        <StatCard
          icon={UserCog}
          label="Organizers"
          value={data?.organizers.totalElements ?? 0}
          hint={pendingOrganizers.length ? `${pendingOrganizers.length} awaiting approval` : undefined}
          loading={loading}
          tone={pendingOrganizers.length ? 'amber' : 'brand'}
        />
        <StatCard
          icon={CalendarDays}
          label="Events"
          value={data?.events.totalElements ?? 0}
          loading={loading}
        />
        <StatCard
          icon={CreditCard}
          label="Bookings"
          value={data?.bookings.totalElements ?? 0}
          loading={loading}
        />
        <StatCard
          icon={TrendingUp}
          label="Confirmed revenue"
          value={formatMoney(revenue)}
          loading={loading}
          tone="green"
        />
        <StatCard
          icon={Shapes}
          label="Categories / venues"
          value={`${data?.categories.totalElements ?? 0} / ${data?.venues.totalElements ?? 0}`}
          loading={loading}
          tone="slate"
        />
      </div>

      {pendingOrganizers.length > 0 && (
        <div className="mt-6 flex flex-wrap items-center gap-3 rounded-xl bg-amber-50 p-4 ring-1 ring-amber-200">
          <Building2 className="size-5 shrink-0 text-amber-600" aria-hidden="true" />
          <p className="flex-1 text-sm text-amber-800">
            <span className="font-medium">{pendingOrganizers.length}</span> organizer
            {pendingOrganizers.length > 1 ? 's are' : ' is'} waiting for approval before they can
            publish events.
          </p>
          <Button to="/admin/organizers" size="sm" variant="secondary">
            Review now
          </Button>
        </div>
      )}

      <Card className="mt-6">
        <CardHeader
          title="Recent bookings"
          description="The latest reservations across all events."
          action={
            <Button to="/admin/payments" variant="secondary" size="sm">
              View payments
            </Button>
          }
        />
        <TableWrap>
          <thead>
            <tr>
              <Th>Booking</Th>
              <Th>Event</Th>
              <Th>Tickets</Th>
              <Th>Amount</Th>
              <Th>Status</Th>
              <Th>Booked</Th>
            </tr>
          </thead>
          <tbody>
            {recentBookings.map((b) => (
              <tr key={b.id} className="hover:bg-slate-50">
                <Td className="font-mono text-xs">{b.bookingCode ?? `#${b.id}`}</Td>
                <Td>
                  <Link
                    to={`/events/${b.eventId}`}
                    className="hover:text-brand-700 text-slate-700"
                  >
                    Event #{b.eventId}
                  </Link>
                </Td>
                <Td>{b.totalTickets}</Td>
                <Td className="whitespace-nowrap">{formatMoney(b.totalAmount, b.currency)}</Td>
                <Td>
                  <Badge>{b.bookingStatus}</Badge>
                </Td>
                <Td className="text-xs whitespace-nowrap">{formatDateTime(b.bookedAt)}</Td>
              </tr>
            ))}
            {!loading && recentBookings.length === 0 && (
              <tr>
                <Td className="py-8 text-center text-slate-400" colSpan={6}>
                  No bookings yet.
                </Td>
              </tr>
            )}
          </tbody>
        </TableWrap>
      </Card>
    </>
  )
}
