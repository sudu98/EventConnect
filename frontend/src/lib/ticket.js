/**
 * Ticket QR helpers — the JS side of
 * `com.project.eventconnect.shared.qrcode.TicketQrPayload`.
 *
 * The payload the backend encodes looks like:
 *
 *   EventConnect Ticket
 *   Nepal Tech Summit 2026
 *   10 May 2026 11:46
 *   TKT-9F2A11C4D0B7
 *
 * so a phone scan says something useful, while the ticket number stays
 * greppable for check-in.
 */

const TICKET_NUMBER = /TKT-[0-9A-Z]+/i

/**
 * What to render in the on-screen QR.
 *
 * Prefers the payload the server stored, so the in-app code and the emailed
 * PDF are byte-identical. Tickets issued before that column held a payload
 * carry a stale UUID, so anything that does not mention the ticket number is
 * ignored in favour of the number itself.
 */
export function ticketQrValue(ticket) {
  if (!ticket) return ''
  const stored = ticket.qrCodeData
  if (stored && ticket.ticketNumber && stored.includes(ticket.ticketNumber)) return stored
  return ticket.ticketNumber ?? ''
}

/**
 * Pulls the ticket number out of whatever the gate scanner produced, or null
 * if there isn't one in there yet.
 *
 * A barcode scanner in keyboard mode types the payload line by line and presses
 * Enter at every newline, so the first few submits carry only the heading and
 * the event name. Returning null for those lets the caller ignore them and act
 * on the one submit that actually contains a number — which is why the ticket
 * number is the payload's last line.
 */
export function extractTicketNumber(scanned) {
  if (!scanned) return null
  const match = TICKET_NUMBER.exec(scanned)
  return match ? match[0].toUpperCase() : null
}
