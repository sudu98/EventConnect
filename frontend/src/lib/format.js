const npr = new Intl.NumberFormat('en-NP', {
  style: 'currency',
  currency: 'NPR',
  minimumFractionDigits: 0,
  maximumFractionDigits: 2,
})

export function formatMoney(amount, currency = 'NPR') {
  const value = Number(amount ?? 0)
  if (currency !== 'NPR') return `${currency} ${value.toLocaleString()}`
  return npr.format(value).replace('NPR', 'Rs.')
}

/** Backend sends LocalDateTime without a zone — treat it as local time. */
function parse(value) {
  if (!value) return null
  const d = new Date(value)
  return Number.isNaN(d.getTime()) ? null : d
}

export function formatDate(value, opts = {}) {
  const d = parse(value)
  if (!d) return '—'
  return d.toLocaleDateString('en-GB', { day: 'numeric', month: 'short', year: 'numeric', ...opts })
}

export function formatTime(value) {
  const d = parse(value)
  if (!d) return '—'
  return d.toLocaleTimeString('en-GB', { hour: '2-digit', minute: '2-digit' })
}

export function formatDateTime(value) {
  const d = parse(value)
  if (!d) return '—'
  return `${formatDate(value)} · ${formatTime(value)}`
}

/** Splits a date into parts for the calendar-chip used on event cards. */
export function dateParts(value) {
  const d = parse(value)
  if (!d) return { day: '--', month: '---' }
  return {
    day: String(d.getDate()).padStart(2, '0'),
    month: d.toLocaleDateString('en-GB', { month: 'short' }).toUpperCase(),
  }
}

export function isPast(value) {
  const d = parse(value)
  return d ? d.getTime() < Date.now() : false
}

/** Converts an ISO string to the value a <input type="datetime-local"> expects. */
export function toInputDateTime(value) {
  const d = parse(value)
  if (!d) return ''
  const pad = (n) => String(n).padStart(2, '0')
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}T${pad(d.getHours())}:${pad(d.getMinutes())}`
}

/** Spring's LocalDateTime parser rejects a trailing Z, so send it naked. */
export function fromInputDateTime(value) {
  if (!value) return null
  return value.length === 16 ? `${value}:00` : value
}

export function titleCase(value) {
  if (!value) return ''
  return String(value)
    .toLowerCase()
    .split('_')
    .map((w) => w.charAt(0).toUpperCase() + w.slice(1))
    .join(' ')
}

export function initials(first = '', last = '') {
  return `${first.charAt(0)}${last.charAt(0)}`.toUpperCase() || '?'
}
