import { useState } from 'react'
import { CheckCircle2, ScanLine, TicketCheck, XCircle } from 'lucide-react'
import { PageHeader } from '@/layouts/DashboardLayout'
import Badge from '@/components/ui/Badge'
import Button from '@/components/ui/Button'
import Card, { CardBody, CardHeader } from '@/components/ui/Card'
import { Select } from '@/components/ui/Field'
import { EmptyState, LoadingState } from '@/components/ui/States'
import { TableWrap, Td, Th } from '@/components/ui/Table'
import { ticketApi } from '@/api'
import { useAuth } from '@/hooks/useAuth'
import { useOrganizerData } from '@/hooks/useOrganizerData'
import { useToast } from '@/hooks/useToast'
import { formatDateTime } from '@/lib/format'
import { extractTicketNumber } from '@/lib/ticket'

export default function CheckIn() {
  const { organizerId } = useAuth()
  const { events, loading } = useOrganizerData(organizerId)
  const toast = useToast()

  const [ticketNumber, setTicketNumber] = useState('')
  const [checking, setChecking] = useState(false)
  const [result, setResult] = useState(null)
  const [eventId, setEventId] = useState('')
  const [checkedIn, setCheckedIn] = useState([])
  const [loadingList, setLoadingList] = useState(false)

  const submit = async (e) => {
    e.preventDefault()
    if (checking || !ticketNumber.trim()) return

    // A scanner in keyboard mode types the whole multi-line QR payload and
    // presses Enter at every newline, so the early submits carry only the
    // heading. Wait for the one that actually contains a ticket number.
    const value = extractTicketNumber(ticketNumber)
    if (!value) {
      setResult({
        ok: false,
        message: 'No ticket number in that scan yet — expected something like TKT-9F2A11C4D0B7.',
      })
      return
    }

    setChecking(true)
    setResult(null)
    try {
      const ticket = await ticketApi.checkIn(value)
      setResult({ ok: true, ticket })
      toast.success(`Ticket ${ticket.ticketNumber} checked in.`)
      setTicketNumber('')
      if (eventId) loadCheckedIn(eventId)
    } catch (err) {
      setResult({ ok: false, message: err.message })
    } finally {
      setChecking(false)
    }
  }

  const loadCheckedIn = async (id) => {
    if (!id) {
      setCheckedIn([])
      return
    }
    setLoadingList(true)
    try {
      setCheckedIn((await ticketApi.checkedInByEvent(id)) ?? [])
    } catch (err) {
      toast.error(err.message)
    } finally {
      setLoadingList(false)
    }
  }

  if (loading) return <LoadingState label="Loading…" />

  return (
    <>
      <PageHeader
        title="Ticket check-in"
        description="Scan or type a ticket number to admit an attendee at the door."
      />

      <div className="grid gap-5 lg:grid-cols-2">
        <Card>
          <CardHeader title="Check in a ticket" />
          <CardBody>
            <form onSubmit={submit} className="space-y-4">
              <div className="space-y-1.5">
                <label htmlFor="ticket" className="block text-sm font-medium text-slate-700">
                  Ticket number
                </label>
                <div className="relative">
                  <ScanLine
                    className="pointer-events-none absolute top-1/2 left-3 size-4.5 -translate-y-1/2 text-slate-400"
                    aria-hidden="true"
                  />
                  <input
                    id="ticket"
                    value={ticketNumber}
                    onChange={(e) => setTicketNumber(e.target.value)}
                    placeholder="Scan the QR or type the number"
                    autoFocus
                    autoComplete="off"
                    className="focus:border-brand-500 focus:ring-brand-100 w-full rounded-lg border border-slate-300 py-2.5 pr-3 pl-10 font-mono text-sm focus:ring-2"
                  />
                </div>
                <p className="text-xs text-slate-500">
                  A barcode scanner in keyboard mode types the number and submits automatically.
                </p>
              </div>

              <Button type="submit" className="w-full" loading={checking}>
                <TicketCheck className="size-4" aria-hidden="true" />
                Check in
              </Button>
            </form>

            {result && (
              <div
                className={`animate-fade-in-up mt-4 rounded-lg p-4 ring-1 ${
                  result.ok ? 'bg-emerald-50 ring-emerald-200' : 'bg-red-50 ring-red-200'
                }`}
                role="status"
              >
                <div className="flex gap-3">
                  {result.ok ? (
                    <CheckCircle2 className="mt-0.5 size-5 shrink-0 text-emerald-600" />
                  ) : (
                    <XCircle className="mt-0.5 size-5 shrink-0 text-red-600" />
                  )}
                  <div className="min-w-0">
                    <p
                      className={`text-sm font-semibold ${
                        result.ok ? 'text-emerald-800' : 'text-red-800'
                      }`}
                    >
                      {result.ok ? 'Admitted' : 'Check-in failed'}
                    </p>
                    {result.ok ? (
                      <div className="mt-1 text-sm text-emerald-700">
                        <p className="font-mono">{result.ticket.ticketNumber}</p>
                        <p className="mt-0.5 text-xs">
                          Checked in {formatDateTime(result.ticket.checkedInAt)}
                        </p>
                      </div>
                    ) : (
                      <p className="mt-0.5 text-sm text-red-700">{result.message}</p>
                    )}
                  </div>
                </div>
              </div>
            )}
          </CardBody>
        </Card>

        <Card>
          <CardHeader title="Who's inside" description="Attendees already checked in." />
          <CardBody className="space-y-4">
            <Select
              label="Event"
              placeholder="Select an event"
              value={eventId}
              onChange={(e) => {
                setEventId(e.target.value)
                loadCheckedIn(e.target.value)
              }}
              options={events.map((ev) => ({ value: String(ev.id), label: ev.title }))}
            />

            {!eventId ? (
              <EmptyState
                icon={TicketCheck}
                title="Pick an event"
                description="Choose one of your events to see who has arrived."
                className="border-0 py-8"
              />
            ) : loadingList ? (
              <LoadingState label="Loading attendees…" />
            ) : checkedIn.length === 0 ? (
              <EmptyState
                icon={TicketCheck}
                title="Nobody yet"
                description="Checked-in attendees will appear here in real time."
                className="border-0 py-8"
              />
            ) : (
              <div className="-mx-5 -mb-5">
                <TableWrap>
                  <thead>
                    <tr>
                      <Th>Ticket</Th>
                      <Th>Status</Th>
                      <Th>Checked in</Th>
                    </tr>
                  </thead>
                  <tbody>
                    {checkedIn.map((t) => (
                      <tr key={t.id}>
                        <Td className="font-mono text-xs">{t.ticketNumber}</Td>
                        <Td>
                          <Badge>{t.ticketStatus}</Badge>
                        </Td>
                        <Td className="text-xs whitespace-nowrap">
                          {formatDateTime(t.checkedInAt)}
                        </Td>
                      </tr>
                    ))}
                  </tbody>
                </TableWrap>
              </div>
            )}
          </CardBody>
        </Card>
      </div>
    </>
  )
}
