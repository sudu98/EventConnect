import { useEffect, useRef, useState } from 'react'
import { Link, NavLink } from 'react-router-dom'
import { ChevronDown, LayoutDashboard, LogOut, Menu, Ticket, User, X } from 'lucide-react'
import Button from './ui/Button'
import NotificationBell from './NotificationBell'
import { homeFor } from '@/lib/routes'
import { useAuth } from '@/hooks/useAuth'
import { initials } from '@/lib/format'

const NAV = [
  { to: '/', label: 'Home', end: true },
  { to: '/events', label: 'Events' },
]

export default function Navbar() {
  const { isAuthenticated, session, role, profile, logout } = useAuth()
  const [menuOpen, setMenuOpen] = useState(false)
  const [mobileOpen, setMobileOpen] = useState(false)
  const menuRef = useRef(null)

  useEffect(() => {
    const onClick = (e) => {
      if (menuRef.current && !menuRef.current.contains(e.target)) setMenuOpen(false)
    }
    document.addEventListener('mousedown', onClick)
    return () => document.removeEventListener('mousedown', onClick)
  }, [])

  const handleLogout = () => {
    setMenuOpen(false)
    setMobileOpen(false)
    logout()
    // A hard navigation, not navigate(): router transitions are deferred, so a
    // client-side hop loses the race against ProtectedRoute redirecting the
    // now-signed-out user to /login. Reloading also drops any in-memory state
    // belonging to the previous session, which is what you want on sign-out.
    window.location.assign('/')
  }

  const linkClass = ({ isActive }) =>
    `text-sm font-medium transition ${
      isActive ? 'text-brand-700' : 'text-slate-600 hover:text-slate-900'
    }`

  return (
    <header className="sticky top-0 z-40 border-b border-slate-200 bg-white/85 backdrop-blur">
      <div className="mx-auto flex h-16 max-w-7xl items-center gap-6 px-4 sm:px-6 lg:px-8">
        <Link to="/" className="flex shrink-0 items-center gap-2">
          <span className="bg-brand-600 grid size-8 place-items-center rounded-lg">
            <Ticket className="size-4.5 text-white" aria-hidden="true" />
          </span>
          <span className="text-lg font-bold tracking-tight text-slate-900">EventConnect</span>
        </Link>

        <nav className="hidden items-center gap-6 md:flex">
          {NAV.map((item) => (
            <NavLink key={item.to} to={item.to} end={item.end} className={linkClass}>
              {item.label}
            </NavLink>
          ))}
          {role === 'ATTENDEE' && (
            <>
              <NavLink to="/my/for-you" className={linkClass}>
                For you
              </NavLink>
              <NavLink to="/my/bookings" className={linkClass}>
                My bookings
              </NavLink>
              <NavLink to="/my/tickets" className={linkClass}>
                My tickets
              </NavLink>
              <NavLink to="/my/ratings" className={linkClass}>
                Rate events
              </NavLink>
            </>
          )}
        </nav>

        <div className="ml-auto hidden items-center gap-3 md:flex">
          {!isAuthenticated ? (
            <>
              <Button to="/login" variant="ghost" size="sm">
                Sign in
              </Button>
              <Button to="/register" size="sm">
                Get started
              </Button>
            </>
          ) : (
            <>
              <NotificationBell />
              <div className="relative" ref={menuRef}>
                <button
                  type="button"
                  onClick={() => setMenuOpen((v) => !v)}
                  className="flex items-center gap-2 rounded-lg py-1.5 pr-2 pl-1.5 transition hover:bg-slate-100"
                  aria-expanded={menuOpen}
                  aria-haspopup="menu"
                >
                  <span className="bg-brand-100 text-brand-700 grid size-8 place-items-center overflow-hidden rounded-full text-xs font-semibold">
                    {profile?.profileImageUrl ? (
                      <img
                        src={profile.profileImageUrl}
                        alt=""
                        className="size-full object-cover"
                      />
                    ) : (
                      initials(profile?.firstName ?? session?.email ?? '', profile?.lastName ?? '')
                    )}
                  </span>
                  <ChevronDown className="size-4 text-slate-400" aria-hidden="true" />
                </button>

                {menuOpen && (
                  <div
                    role="menu"
                    className="animate-fade-in-up absolute right-0 mt-2 w-60 overflow-hidden rounded-xl bg-white shadow-lg ring-1 ring-slate-200"
                  >
                    <div className="border-b border-slate-100 px-4 py-3">
                      <p className="truncate text-sm font-medium text-slate-900">
                        {session?.email}
                      </p>
                      <p className="text-xs text-slate-500 capitalize">{role?.toLowerCase()}</p>
                    </div>
                    <div className="p-1">
                      {role !== 'ATTENDEE' && (
                        <MenuItem to={homeFor(role)} icon={LayoutDashboard} onSelect={setMenuOpen}>
                          Dashboard
                        </MenuItem>
                      )}
                      <MenuItem to="/my/profile" icon={User} onSelect={setMenuOpen}>
                        My profile
                      </MenuItem>
                      {role === 'ATTENDEE' && (
                        <MenuItem to="/my/tickets" icon={Ticket} onSelect={setMenuOpen}>
                          My tickets
                        </MenuItem>
                      )}
                      <button
                        type="button"
                        role="menuitem"
                        onClick={handleLogout}
                        className="flex w-full items-center gap-2.5 rounded-lg px-3 py-2 text-sm text-red-600 transition hover:bg-red-50"
                      >
                        <LogOut className="size-4" aria-hidden="true" />
                        Sign out
                      </button>
                    </div>
                  </div>
                )}
              </div>
            </>
          )}
        </div>

        <button
          type="button"
          onClick={() => setMobileOpen((v) => !v)}
          className="ml-auto rounded-lg p-2 text-slate-600 transition hover:bg-slate-100 md:hidden"
          aria-label="Toggle navigation menu"
          aria-expanded={mobileOpen}
        >
          {mobileOpen ? <X className="size-5" /> : <Menu className="size-5" />}
        </button>
      </div>

      {mobileOpen && (
        <div className="border-t border-slate-200 bg-white px-4 py-3 md:hidden">
          <nav className="flex flex-col gap-1">
            {NAV.map((item) => (
              <MobileLink key={item.to} to={item.to} onSelect={setMobileOpen}>
                {item.label}
              </MobileLink>
            ))}
            {isAuthenticated ? (
              <>
                {role === 'ATTENDEE' && (
                  <>
                    <MobileLink to="/my/for-you" onSelect={setMobileOpen}>
                      For you
                    </MobileLink>
                    <MobileLink to="/my/bookings" onSelect={setMobileOpen}>
                      My bookings
                    </MobileLink>
                    <MobileLink to="/my/tickets" onSelect={setMobileOpen}>
                      My tickets
                    </MobileLink>
                    <MobileLink to="/my/ratings" onSelect={setMobileOpen}>
                      Rate events
                    </MobileLink>
                  </>
                )}
                {role !== 'ATTENDEE' && (
                  <MobileLink to={homeFor(role)} onSelect={setMobileOpen}>
                    Dashboard
                  </MobileLink>
                )}
                <MobileLink to="/my/profile" onSelect={setMobileOpen}>
                  My profile
                </MobileLink>
                <button
                  type="button"
                  onClick={handleLogout}
                  className="rounded-lg px-3 py-2 text-left text-sm font-medium text-red-600 hover:bg-red-50"
                >
                  Sign out
                </button>
              </>
            ) : (
              <div className="mt-2 flex gap-2">
                <Button to="/login" variant="secondary" className="flex-1">
                  Sign in
                </Button>
                <Button to="/register" className="flex-1">
                  Get started
                </Button>
              </div>
            )}
          </nav>
        </div>
      )}
    </header>
  )
}

function MenuItem({ to, icon: Icon, children, onSelect }) {
  return (
    <Link
      to={to}
      role="menuitem"
      onClick={() => onSelect(false)}
      className="flex items-center gap-2.5 rounded-lg px-3 py-2 text-sm text-slate-700 transition hover:bg-slate-100"
    >
      <Icon className="size-4 text-slate-400" aria-hidden="true" />
      {children}
    </Link>
  )
}

function MobileLink({ to, children, onSelect }) {
  return (
    <NavLink
      to={to}
      onClick={() => onSelect(false)}
      className={({ isActive }) =>
        `rounded-lg px-3 py-2 text-sm font-medium transition ${
          isActive ? 'bg-brand-50 text-brand-700' : 'text-slate-700 hover:bg-slate-100'
        }`
      }
    >
      {children}
    </NavLink>
  )
}
