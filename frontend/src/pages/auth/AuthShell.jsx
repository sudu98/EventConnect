import { Link } from 'react-router-dom'
import { CheckCircle2, Ticket } from 'lucide-react'

const POINTS = [
  'Browse and book events in a few taps',
  'Pay securely with eSewa and get your QR ticket by email',
  'Organizers get a full dashboard for events and bookings',
]

/** Two-pane shell shared by the sign-in and sign-up screens. */
export default function AuthShell({ title, subtitle, children, footer }) {
  return (
    <div className="grid min-h-dvh lg:grid-cols-2">
      <div className="flex flex-col justify-center px-4 py-12 sm:px-8 lg:px-16">
        <div className="mx-auto w-full max-w-sm">
          <Link to="/" className="mb-8 inline-flex items-center gap-2">
            <span className="bg-brand-600 grid size-9 place-items-center rounded-lg">
              <Ticket className="size-5 text-white" aria-hidden="true" />
            </span>
            <span className="text-lg font-bold tracking-tight text-slate-900">EventConnect</span>
          </Link>

          <h1 className="text-2xl font-bold tracking-tight text-slate-900">{title}</h1>
          <p className="mt-1.5 text-sm text-slate-500">{subtitle}</p>

          <div className="mt-7">{children}</div>

          {footer && <div className="mt-6 text-center text-sm text-slate-500">{footer}</div>}
        </div>
      </div>

      <div className="from-brand-700 to-brand-900 relative hidden bg-gradient-to-br lg:flex lg:flex-col lg:justify-center lg:px-16">
        <div
          className="absolute inset-0 opacity-20 [background-image:radial-gradient(circle_at_30%_30%,white_1px,transparent_1px)] [background-size:32px_32px]"
          aria-hidden="true"
        />
        <div className="relative max-w-md">
          <h2 className="text-3xl font-bold tracking-tight text-white">
            Every event, one platform.
          </h2>
          <p className="text-brand-100 mt-3">
            EventConnect brings organizers, attendees and administrators together — from publishing
            an event to scanning tickets at the door.
          </p>
          <ul className="mt-8 space-y-3.5">
            {POINTS.map((point) => (
              <li key={point} className="text-brand-50 flex gap-3 text-sm">
                <CheckCircle2 className="text-brand-300 mt-0.5 size-5 shrink-0" aria-hidden="true" />
                {point}
              </li>
            ))}
          </ul>
        </div>
      </div>
    </div>
  )
}
