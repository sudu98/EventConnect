import { Link } from 'react-router-dom'
import { Ticket } from 'lucide-react'

export default function Footer() {
  return (
    <footer className="mt-auto border-t border-slate-200 bg-white">
      <div className="mx-auto grid max-w-7xl gap-8 px-4 py-10 sm:px-6 md:grid-cols-4 lg:px-8">
        <div className="md:col-span-2">
          <Link to="/" className="flex items-center gap-2">
            <span className="bg-brand-600 grid size-8 place-items-center rounded-lg">
              <Ticket className="size-4.5 text-white" aria-hidden="true" />
            </span>
            <span className="text-lg font-bold tracking-tight text-slate-900">EventConnect</span>
          </Link>
          <p className="mt-3 max-w-sm text-sm text-slate-500">
            Discover events, book tickets and manage everything in one place — built for organizers
            and attendees across Nepal.
          </p>
        </div>

        <div>
          <h3 className="text-sm font-semibold text-slate-900">Explore</h3>
          <ul className="mt-3 space-y-2 text-sm text-slate-500">
            <li>
              <Link to="/events" className="hover:text-brand-700 transition">
                Browse events
              </Link>
            </li>
            <li>
              <Link to="/register" className="hover:text-brand-700 transition">
                Create an account
              </Link>
            </li>
            <li>
              <Link to="/login" className="hover:text-brand-700 transition">
                Sign in
              </Link>
            </li>
          </ul>
        </div>

        <div>
          <h3 className="text-sm font-semibold text-slate-900">For organizers</h3>
          <ul className="mt-3 space-y-2 text-sm text-slate-500">
            <li>
              <Link to="/organizer" className="hover:text-brand-700 transition">
                Organizer dashboard
              </Link>
            </li>
            <li>
              <Link to="/organizer/events/new" className="hover:text-brand-700 transition">
                Publish an event
              </Link>
            </li>
          </ul>
        </div>
      </div>

      <div className="border-t border-slate-100 py-5">
        <p className="text-center text-xs text-slate-400">
          © {new Date().getFullYear()} EventConnect · A major project by Team Tech Spark, NCIT
        </p>
      </div>
    </footer>
  )
}
