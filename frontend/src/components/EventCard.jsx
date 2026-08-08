import { Link } from 'react-router-dom'
import { CalendarDays, MapPin, Ticket } from 'lucide-react'
import Badge from './ui/Badge'
import { dateParts, formatMoney, formatTime } from '@/lib/format'

export default function EventCard({ event }) {
  const { day, month } = dateParts(event.startDateTime)

  return (
    <Link
      to={`/events/${event.id}`}
      className="group flex flex-col overflow-hidden rounded-xl bg-white ring-1 ring-slate-200 transition hover:-translate-y-0.5 hover:shadow-lg hover:ring-slate-300"
    >
      <div className="relative aspect-16/9 overflow-hidden bg-slate-100">
        {event.bannerImageUrl ? (
          <img
            src={event.bannerImageUrl}
            alt=""
            loading="lazy"
            className="size-full object-cover transition duration-300 group-hover:scale-105"
          />
        ) : (
          <div className="from-brand-100 grid size-full place-items-center bg-gradient-to-br to-slate-100">
            <Ticket className="text-brand-300 size-9" aria-hidden="true" />
          </div>
        )}

        <div className="absolute top-3 left-3 flex flex-col items-center rounded-lg bg-white/95 px-2.5 py-1.5 shadow-sm backdrop-blur">
          <span className="text-base leading-none font-bold text-slate-900">{day}</span>
          <span className="text-brand-600 mt-0.5 text-[10px] leading-none font-semibold">
            {month}
          </span>
        </div>

        {event.status && (
          <div className="absolute top-3 right-3">
            <Badge>{event.status}</Badge>
          </div>
        )}
      </div>

      <div className="flex flex-1 flex-col p-4">
        {event.categoryName && (
          <span className="text-brand-600 text-xs font-semibold tracking-wide uppercase">
            {event.categoryName}
          </span>
        )}
        <h3 className="group-hover:text-brand-700 mt-1 line-clamp-2 font-semibold text-slate-900 transition">
          {event.title}
        </h3>

        <div className="mt-3 space-y-1.5 text-sm text-slate-500">
          <p className="flex items-center gap-1.5">
            <CalendarDays className="size-4 shrink-0" aria-hidden="true" />
            <span className="truncate">
              {day} {month} · {formatTime(event.startDateTime)}
            </span>
          </p>
          <p className="flex items-center gap-1.5">
            <MapPin className="size-4 shrink-0" aria-hidden="true" />
            <span className="truncate">{event.venueName ?? 'Venue to be announced'}</span>
          </p>
        </div>

        <div className="mt-4 flex items-end justify-between border-t border-slate-100 pt-3">
          <div>
            <p className="text-[11px] text-slate-400">From</p>
            <p className="font-semibold text-slate-900">{formatMoney(event.basePrice)}</p>
          </div>
          <span className="text-brand-600 text-sm font-medium">View details →</span>
        </div>
      </div>
    </Link>
  )
}
