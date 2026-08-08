import { useMemo } from 'react'
import { Link } from 'react-router-dom'
import { Building2, CalendarDays, CalendarPlus, Ticket, TrendingUp, Users } from 'lucide-react'
import { PageHeader } from '@/layouts/DashboardLayout'
import Badge from '@/components/ui/Badge'
import Button from '@/components/ui/Button'
import Card, { CardBody, CardHeader } from '@/components/ui/Card'
import StatCard from '@/components/StatCard'
import { EmptyState, ErrorState } from '@/components/ui/States'
import { Td, TableWrap, Th } from '@/components/ui/Table'
import { useAuth } from '@/hooks/useAuth'
import { useOrganizerData } from '@/hooks/useOrganizerData'
import { formatDateTime, formatMoney, isPast } from '@/lib/format'

export default function OrganizerDashboard() {
  const { organizerId, profile, profileLoading } = useAuth()
  const { events, bookings, loading, error, reload } = useOrganizerData(organizerId)

  const stats = useMemo(() => {
    const confirmed = bookings.filter((b) => b.bookingStatus === 'CONFIRMED')
    return {
      events: events.length,
      upcoming: events.filter((e) => !isPast(e.startDateTime) && e.status !== 'CANCELLED').length,
      tickets: confirmed.reduce((sum, b) => sum + (b.totalTickets ?? 0), 0),
      revenue: confirmed.reduce((sum, b) => sum + Number(b.totalAmount ?? 0), 0),
    }
  }, [events, bookings])

  const upcoming = useMemo(
    () =>
      [...events]
        .filter((e) => !isPast(e.startDateTime))
        .sort((a, b) => new Date(a.startDateTime) - new Date(b.startDateTime))
        .slice(0, 5),
    [events],
  )

  // Onboarding gate — events require an organizer profile id.
  if (!profileLoading && !profile) {
    return (
      <>
        <PageHeader title="Organizer console" />
        <EmptyState
          icon={Building2}
          title="Set up your business profile"
          description="Before publishing events we need your business details for invoicing and verification."
          action={<Button to="/organizer/profile">Create business profile</Button>}
        />
      </>
    )
  }

  return (
    <>
      <PageHeader
        title={profile?.businessName ? `Welcome, ${profile.businessName}` : 'Organizer console'}
        description="Your events, bookings and revenue at a glance."
        action={
          <Button to="/organizer/events/new">
            <CalendarPlus className="size-4" aria-hidden="true" />
            New event
          </Button>
        }
      />

      {profile?.organizerStatus && profile.organizerStatus !== 'ACTIVE' && (
        <div className="mb-6 rounded-xl bg-amber-50 p-4 ring-1 ring-amber-200">
          <p className="text-sm font-medium text-amber-800">
            Your organizer account is {profile.organizerStatus.toLowerCase()}.
          </p>
          <p className="mt-0.5 text-sm text-amber-700">
            An administrator needs to activate it before your events go live.
          </p>
        </div>
      )}

      <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
        <StatCard icon={CalendarDays} label="Total events" value={stats.events} loading={loading} />
        <StatCard
          icon={TrendingUp}
          label="Upcoming"
          value={stats.upcoming}
          loading={loading}
          tone="amber"
        />
        <StatCard
          icon={Ticket}
          label="Tickets sold"
          value={stats.tickets}
          loading={loading}
          tone="green"
        />
        <StatCard
          icon={Users}
          label="Revenue"
          value={formatMoney(stats.revenue)}
          hint="Confirmed bookings"
          loading={loading}
          tone="green"
        />
      </div>

      {error ? (
        <ErrorState error={error} onRetry={reload} className="mt-6" />
      ) : (
        <Card className="mt-6">
          <CardHeader
            title="Upcoming events"
            description="Your next five scheduled events."
            action={
              <Button to="/organizer/events" variant="secondary" size="sm">
                View all
              </Button>
            }
          />
          {upcoming.length === 0 ? (
            <CardBody>
              <EmptyState
                icon={CalendarDays}
                title="No upcoming events"
                description="Publish an event to start selling tickets."
                action={
                  <Button to="/organizer/events/new" size="sm">
                    Create event
                  </Button>
                }
                className="border-0"
              />
            </CardBody>
          ) : (
            <TableWrap>
              <thead>
                <tr>
                  <Th>Event</Th>
                  <Th>Starts</Th>
                  <Th>Price</Th>
                  <Th>Status</Th>
                  <Th className="text-right">Bookings</Th>
                </tr>
              </thead>
              <tbody>
                {upcoming.map((event) => {
                  const count = bookings.filter(
                    (b) => b.eventId === event.id && b.bookingStatus === 'CONFIRMED',
                  ).length
                  return (
                    <tr key={event.id} className="hover:bg-slate-50">
                      <Td>
                        <Link
                          to={`/organizer/events/${event.id}/edit`}
                          className="hover:text-brand-700 font-medium text-slate-900"
                        >
                          {event.title}
                        </Link>
                        <span className="block text-xs text-slate-400">{event.venueName}</span>
                      </Td>
                      <Td className="whitespace-nowrap">{formatDateTime(event.startDateTime)}</Td>
                      <Td className="whitespace-nowrap">{formatMoney(event.basePrice)}</Td>
                      <Td>
                        <Badge>{event.status}</Badge>
                      </Td>
                      <Td className="text-right font-medium">{count}</Td>
                    </tr>
                  )
                })}
              </tbody>
            </TableWrap>
          )}
        </Card>
      )}
    </>
  )
}
