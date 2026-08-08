import { useState } from 'react'
import { Link, NavLink, Outlet } from 'react-router-dom'
import {
  Building2,
  CalendarDays,
  CreditCard,
  LayoutDashboard,
  LogOut,
  Menu,
  ScanLine,
  Shapes,
  Ticket,
  UserCog,
  Users,
  X,
} from 'lucide-react'
import { useAuth } from '@/hooks/useAuth'
import { initials } from '@/lib/format'
import { ROLES } from '@/lib/constants'

const ADMIN_NAV = [
  { to: '/admin', label: 'Overview', icon: LayoutDashboard, end: true },
  { to: '/admin/users', label: 'Users', icon: Users },
  { to: '/admin/organizers', label: 'Organizers', icon: UserCog },
  { to: '/admin/categories', label: 'Categories', icon: Shapes },
  { to: '/admin/venues', label: 'Venues', icon: Building2 },
  { to: '/admin/bookings', label: 'Bookings', icon: Ticket },
  { to: '/admin/payments', label: 'Payments', icon: CreditCard },
]

const ORGANIZER_NAV = [
  { to: '/organizer', label: 'Overview', icon: LayoutDashboard, end: true },
  { to: '/organizer/events', label: 'My events', icon: CalendarDays },
  { to: '/organizer/bookings', label: 'Bookings', icon: Ticket },
  { to: '/organizer/check-in', label: 'Check-in', icon: ScanLine },
  { to: '/organizer/profile', label: 'Business profile', icon: Building2 },
]

export default function DashboardLayout() {
  const { role, session, profile, logout } = useAuth()
  const [open, setOpen] = useState(false)

  const nav = role === ROLES.ADMIN ? ADMIN_NAV : ORGANIZER_NAV
  const title = role === ROLES.ADMIN ? 'Admin console' : 'Organizer console'

  const handleLogout = () => {
    logout()
    // Hard navigation — see the note in Navbar.jsx.
    window.location.assign('/')
  }

  return (
    <div className="min-h-dvh bg-slate-50 lg:flex">
      {/* Mobile top bar */}
      <div className="flex h-14 items-center gap-3 border-b border-slate-200 bg-white px-4 lg:hidden">
        <button
          type="button"
          onClick={() => setOpen(true)}
          className="rounded-lg p-2 text-slate-600 hover:bg-slate-100"
          aria-label="Open menu"
        >
          <Menu className="size-5" />
        </button>
        <span className="font-semibold text-slate-900">{title}</span>
      </div>

      {open && (
        <div
          className="fixed inset-0 z-40 bg-slate-900/40 lg:hidden"
          onClick={() => setOpen(false)}
          aria-hidden="true"
        />
      )}

      <aside
        className={`fixed inset-y-0 left-0 z-50 flex w-64 shrink-0 flex-col border-r border-slate-200 bg-white transition-transform lg:static lg:translate-x-0 ${
          open ? 'translate-x-0' : '-translate-x-full'
        }`}
      >
        <div className="flex h-16 items-center gap-2 border-b border-slate-200 px-4">
          <Link to="/" className="flex items-center gap-2">
            <span className="bg-brand-600 grid size-8 place-items-center rounded-lg">
              <Ticket className="size-4.5 text-white" aria-hidden="true" />
            </span>
            <span className="font-bold tracking-tight text-slate-900">EventConnect</span>
          </Link>
          <button
            type="button"
            onClick={() => setOpen(false)}
            className="ml-auto rounded-lg p-1.5 text-slate-500 hover:bg-slate-100 lg:hidden"
            aria-label="Close menu"
          >
            <X className="size-5" />
          </button>
        </div>

        <nav className="flex-1 space-y-1 overflow-y-auto p-3">
          <p className="px-3 pt-2 pb-1 text-[11px] font-semibold tracking-wider text-slate-400 uppercase">
            {title}
          </p>
          {nav.map(({ to, label, icon: Icon, end }) => (
            <NavLink
              key={to}
              to={to}
              end={end}
              onClick={() => setOpen(false)}
              className={({ isActive }) =>
                `flex items-center gap-3 rounded-lg px-3 py-2 text-sm font-medium transition ${
                  isActive
                    ? 'bg-brand-50 text-brand-700'
                    : 'text-slate-600 hover:bg-slate-100 hover:text-slate-900'
                }`
              }
            >
              <Icon className="size-4.5 shrink-0" aria-hidden="true" />
              {label}
            </NavLink>
          ))}
        </nav>

        <div className="border-t border-slate-200 p-3">
          <div className="flex items-center gap-2.5 px-2 py-2">
            <span className="bg-brand-100 text-brand-700 grid size-9 shrink-0 place-items-center overflow-hidden rounded-full text-xs font-semibold">
              {profile?.profileImageUrl ? (
                <img src={profile.profileImageUrl} alt="" className="size-full object-cover" />
              ) : (
                initials(profile?.firstName ?? session?.email ?? '', profile?.lastName ?? '')
              )}
            </span>
            <div className="min-w-0 flex-1">
              <p className="truncate text-sm font-medium text-slate-900">
                {profile?.businessName ?? session?.email}
              </p>
              <p className="text-xs text-slate-500 capitalize">{role?.toLowerCase()}</p>
            </div>
          </div>
          <button
            type="button"
            onClick={handleLogout}
            className="mt-1 flex w-full items-center gap-3 rounded-lg px-3 py-2 text-sm font-medium text-red-600 transition hover:bg-red-50"
          >
            <LogOut className="size-4.5" aria-hidden="true" />
            Sign out
          </button>
        </div>
      </aside>

      <main className="min-w-0 flex-1">
        <div className="mx-auto max-w-6xl p-4 sm:p-6 lg:p-8">
          <Outlet />
        </div>
      </main>
    </div>
  )
}

export function PageHeader({ title, description, action }) {
  return (
    <div className="mb-6 flex flex-wrap items-end justify-between gap-3">
      <div>
        <h1 className="text-xl font-bold tracking-tight text-slate-900 sm:text-2xl">{title}</h1>
        {description && <p className="mt-1 text-sm text-slate-500">{description}</p>}
      </div>
      {action}
    </div>
  )
}
