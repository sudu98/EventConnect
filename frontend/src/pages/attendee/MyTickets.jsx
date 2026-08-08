import { useCallback, useState } from 'react'
import { Link } from 'react-router-dom'
import { CalendarDays, Download, MapPin, Printer, TicketX } from 'lucide-react'
import Badge from '@/components/ui/Badge'
import Button from '@/components/ui/Button'
import Card from '@/components/ui/Card'
import QrCode from '@/components/QrCode'
import Modal from '@/components/ui/Modal'
import { EmptyState, ErrorState, LoadingState } from '@/components/ui/States'
import { Pagination } from '@/components/ui/Table'
import { eventApi, ticketApi } from '@/api'
import { useAsync } from '@/hooks/useAsync'
import { useAuth } from '@/hooks/useAuth'
import { useToast } from '@/hooks/useToast'
import { saveBlob } from '@/lib/apiClient'
import { formatDateTime } from '@/lib/format'
import { ticketQrValue } from '@/lib/ticket'

export default function MyTickets() {
  const { attendeeId, profileLoading } = useAuth()
  const toast = useToast()
  const [page, setPage] = useState(0)
  const [selected, setSelected] = useState(null)
  const [downloading, setDownloading] = useState(null)

  // Same PDF the backend emailed at purchase — regenerated on demand so a lost
  // email is not a lost ticket.
  const downloadPdf = async (ticketNumber) => {
    setDownloading(ticketNumber)
    try {
      saveBlob(await ticketApi.downloadPdf(ticketNumber), `ticket-${ticketNumber}.pdf`)
    } catch (err) {
      toast.error(err.message)
    } finally {
      setDownloading(null)
    }
  }

  const load = useCallback(async () => {
    if (!attendeeId) return null
    const res = await ticketApi.byAttendee(attendeeId, page, 12)

    // Ticket rows only carry ids, so hydrate the event details for display.
    const events = {}
    await Promise.all(
      [...new Set(res.content.map((t) => t.eventId))].map(async (id) => {
        events[id] = await eventApi.getById(id).catch(() => null)
      }),
    )
    return { ...res, events }
  }, [attendeeId, page])

  const { data, loading, error, reload } = useAsync(load)

  if (profileLoading || loading) return <LoadingState label="Loading your tickets…" />

  if (!attendeeId) {
    return (
      <div className="mx-auto max-w-3xl px-4 py-10">
        <EmptyState
          icon={TicketX}
          title="Complete your profile first"
          description="Your tickets appear here once you have an attendee profile and a paid booking."
          action={<Button to="/my/profile/setup">Complete profile</Button>}
        />
      </div>
    )
  }

  return (
    <div className="mx-auto max-w-5xl px-4 py-8 sm:px-6 lg:px-8">
      <h1 className="text-2xl font-bold tracking-tight text-slate-900">My tickets</h1>
      <p className="mt-1 text-sm text-slate-500">
        Show the QR code at the venue entrance for check-in.
      </p>

      <div className="mt-6">
        {error ? (
          <ErrorState error={error} onRetry={reload} />
        ) : !data?.content?.length ? (
          <EmptyState
            icon={TicketX}
            title="No tickets yet"
            description="Once a booking is paid, its ticket shows up here with a scannable QR code."
            action={<Button to="/events">Browse events</Button>}
          />
        ) : (
          <>
            <div className="grid gap-4 sm:grid-cols-2">
              {data.content.map((ticket) => (
                <TicketCard
                  key={ticket.id}
                  ticket={ticket}
                  event={data.events[ticket.eventId]}
                  onOpen={() => setSelected({ ticket, event: data.events[ticket.eventId] })}
                  onDownload={() => downloadPdf(ticket.ticketNumber)}
                  downloading={downloading === ticket.ticketNumber}
                />
              ))}
            </div>
            <Pagination
              page={data.page}
              totalPages={data.totalPages}
              totalElements={data.totalElements}
              onChange={setPage}
              className="mt-4"
            />
          </>
        )}
      </div>

      <Modal
        open={Boolean(selected)}
        onClose={() => setSelected(null)}
        title={selected?.event?.title ?? 'Your ticket'}
        description={selected?.ticket?.ticketNumber}
        footer={
          <>
            <Button variant="secondary" onClick={() => window.print()}>
              <Printer className="size-4" aria-hidden="true" />
              Print
            </Button>
            <Button
              onClick={() => downloadPdf(selected.ticket.ticketNumber)}
              loading={downloading === selected?.ticket?.ticketNumber}
            >
              <Download className="size-4" aria-hidden="true" />
              Download PDF
            </Button>
          </>
        }
      >
        {selected && (
          <div className="text-center">
            <QrCode
              value={ticketQrValue(selected.ticket)}
              label={selected.ticket.ticketNumber}
              size={220}
              className="mx-auto"
            />
            <p className="mt-4 font-mono text-sm font-semibold tracking-wider text-slate-900">
              {selected.ticket.ticketNumber}
            </p>
            <div className="mt-4">
              <Badge>{selected.ticket.ticketStatus}</Badge>
            </div>
            {selected.event && (
              <dl className="mt-5 space-y-1.5 border-t border-slate-100 pt-4 text-left text-sm">
                <div className="flex justify-between">
                  <dt className="text-slate-500">When</dt>
                  <dd className="font-medium text-slate-800">
                    {formatDateTime(selected.event.startDateTime)}
                  </dd>
                </div>
                <div className="flex justify-between gap-4">
                  <dt className="text-slate-500">Where</dt>
                  <dd className="truncate text-right font-medium text-slate-800">
                    {selected.event.venueName ?? '—'}
                  </dd>
                </div>
                <div className="flex justify-between">
                  <dt className="text-slate-500">Issued</dt>
                  <dd className="font-medium text-slate-800">
                    {formatDateTime(selected.ticket.issuedAt)}
                  </dd>
                </div>
              </dl>
            )}
          </div>
        )}
      </Modal>
    </div>
  )
}

function TicketCard({ ticket, event, onOpen, onDownload, downloading }) {
  return (
    <Card className="overflow-hidden">
      <div className="flex gap-4 p-4">
        <button
          type="button"
          onClick={onOpen}
          className="shrink-0 rounded-lg ring-slate-200 transition hover:ring-2"
          aria-label="Enlarge QR code"
        >
          <QrCode value={ticketQrValue(ticket)} label={ticket.ticketNumber} size={92} />
        </button>

        <div className="min-w-0 flex-1">
          <Badge>{ticket.ticketStatus}</Badge>
          <h2 className="mt-1.5 truncate font-semibold text-slate-900">
            {event ? (
              <Link to={`/events/${event.id}`} className="hover:text-brand-700 transition">
                {event.title}
              </Link>
            ) : (
              `Event #${ticket.eventId}`
            )}
          </h2>

          {event && (
            <div className="mt-1.5 space-y-1 text-xs text-slate-500">
              <p className="flex items-center gap-1.5">
                <CalendarDays className="size-3.5 shrink-0" aria-hidden="true" />
                <span className="truncate">{formatDateTime(event.startDateTime)}</span>
              </p>
              <p className="flex items-center gap-1.5">
                <MapPin className="size-3.5 shrink-0" aria-hidden="true" />
                <span className="truncate">{event.venueName ?? '—'}</span>
              </p>
            </div>
          )}

          <p className="mt-2 truncate font-mono text-[11px] tracking-wide text-slate-400">
            {ticket.ticketNumber}
          </p>

          <Button
            variant="ghost"
            size="sm"
            className="mt-2 -ml-2"
            onClick={onDownload}
            loading={downloading}
          >
            <Download className="size-3.5" aria-hidden="true" />
            PDF
          </Button>
        </div>
      </div>
    </Card>
  )
}
