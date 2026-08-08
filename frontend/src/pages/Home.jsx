import { useMemo, useState } from 'react'
import { useNavigate, Link } from 'react-router-dom'
import { ArrowRight, CalendarCheck, Search, ShieldCheck, Sparkles, Zap } from 'lucide-react'
import Button from '@/components/ui/Button'
import EventCard from '@/components/EventCard'
import { EmptyState, ErrorState, Skeleton } from '@/components/ui/States'
import { useEventCatalog } from '@/hooks/useEventCatalog'
import { isPast } from '@/lib/format'

const FEATURES = [
  {
    icon: Search,
    title: 'Find what fits',
    body: 'Browse by category, city and date to land on events you actually care about.',
  },
  {
    icon: Zap,
    title: 'Pay with eSewa',
    body: 'Checkout in seconds. Your ticket and QR code arrive by email the moment payment clears.',
  },
  {
    icon: ShieldCheck,
    title: 'Secure by design',
    body: 'JWT-backed sessions and role-based access keep every booking and payment protected.',
  },
]

export default function Home() {
  const { events, categories, loading, error, reload } = useEventCatalog()
  const [query, setQuery] = useState('')
  const navigate = useNavigate()

  const upcoming = useMemo(
    () =>
      events
        .filter((e) => !isPast(e.startDateTime) && e.status !== 'CANCELLED')
        .sort((a, b) => new Date(a.startDateTime) - new Date(b.startDateTime))
        .slice(0, 6),
    [events],
  )

  const featuredCategories = useMemo(
    () => categories.filter((c) => c.status === 'ACTIVE').slice(0, 8),
    [categories],
  )

  const onSearch = (e) => {
    e.preventDefault()
    navigate(query.trim() ? `/events?q=${encodeURIComponent(query.trim())}` : '/events')
  }

  return (
    <>
      {/* Hero */}
      <section className="from-brand-700 via-brand-600 to-brand-800 relative overflow-hidden bg-gradient-to-br">
        <div
          className="absolute inset-0 opacity-20 [background-image:radial-gradient(circle_at_20%_20%,white_1px,transparent_1px)] [background-size:32px_32px]"
          aria-hidden="true"
        />
        <div className="relative mx-auto max-w-7xl px-4 py-20 sm:px-6 sm:py-28 lg:px-8">
          <div className="max-w-2xl">
            <span className="text-brand-100 inline-flex items-center gap-1.5 rounded-full bg-white/15 px-3 py-1 text-xs font-medium ring-1 ring-white/25">
              <Sparkles className="size-3.5" aria-hidden="true" />
              Every event in Nepal, one platform
            </span>
            <h1 className="mt-5 text-4xl font-bold tracking-tight text-white sm:text-5xl lg:text-6xl">
              Book your next experience
            </h1>
            <p className="text-brand-100 mt-4 max-w-xl text-base sm:text-lg">
              Concerts, conferences, workshops and meetups — discover them, reserve your seat and
              pay securely with eSewa. Your ticket lands in your inbox instantly.
            </p>

            <form onSubmit={onSearch} className="mt-8 flex max-w-lg gap-2">
              <div className="relative flex-1">
                <Search
                  className="pointer-events-none absolute top-1/2 left-3.5 size-4.5 -translate-y-1/2 text-slate-400"
                  aria-hidden="true"
                />
                <input
                  value={query}
                  onChange={(e) => setQuery(e.target.value)}
                  placeholder="Search events, venues, organizers…"
                  aria-label="Search events"
                  className="h-12 w-full rounded-lg border-0 pr-3 pl-11 text-sm text-slate-900 shadow-lg outline-none placeholder:text-slate-400"
                />
              </div>
              <Button type="submit" size="lg" variant="secondary" className="shrink-0 shadow-lg">
                Search
              </Button>
            </form>

            <div className="mt-8 flex flex-wrap gap-3">
              <Button to="/events" size="lg" variant="secondary">
                Browse all events
              </Button>
              <Button
                to="/register"
                size="lg"
                className="border border-white/30 bg-white/10 text-white hover:bg-white/20"
              >
                Become an organizer
                <ArrowRight className="size-4" aria-hidden="true" />
              </Button>
            </div>
          </div>
        </div>
      </section>

      {/* Categories */}
      {featuredCategories.length > 0 && (
        <section className="border-b border-slate-200 bg-white">
          <div className="no-scrollbar mx-auto flex max-w-7xl gap-2.5 overflow-x-auto px-4 py-4 sm:px-6 lg:px-8">
            {featuredCategories.map((c) => (
              <Link
                key={c.id}
                to={`/events?category=${encodeURIComponent(c.name)}`}
                className="hover:border-brand-300 hover:bg-brand-50 hover:text-brand-700 shrink-0 rounded-full border border-slate-200 px-4 py-1.5 text-sm font-medium text-slate-600 transition"
              >
                {c.name}
              </Link>
            ))}
          </div>
        </section>
      )}

      {/* Upcoming */}
      <section className="mx-auto max-w-7xl px-4 py-14 sm:px-6 lg:px-8">
        <div className="flex flex-wrap items-end justify-between gap-3">
          <div>
            <h2 className="text-2xl font-bold tracking-tight text-slate-900">Upcoming events</h2>
            <p className="mt-1 text-sm text-slate-500">
              Happening soon — grab a seat before it sells out.
            </p>
          </div>
          <Button to="/events" variant="secondary" size="sm">
            View all
            <ArrowRight className="size-4" aria-hidden="true" />
          </Button>
        </div>

        <div className="mt-7">
          {loading ? (
            <div className="grid gap-5 sm:grid-cols-2 lg:grid-cols-3">
              {Array.from({ length: 6 }).map((_, i) => (
                <div key={i} className="overflow-hidden rounded-xl bg-white ring-1 ring-slate-200">
                  <Skeleton className="aspect-16/9 rounded-none" />
                  <div className="space-y-2.5 p-4">
                    <Skeleton className="h-3 w-20" />
                    <Skeleton className="h-4 w-4/5" />
                    <Skeleton className="h-3 w-3/5" />
                  </div>
                </div>
              ))}
            </div>
          ) : error ? (
            <ErrorState error={error} onRetry={reload} />
          ) : upcoming.length === 0 ? (
            <EmptyState
              icon={CalendarCheck}
              title="No upcoming events yet"
              description="Once organizers publish events they will show up here."
              action={
                <Button to="/register" size="sm">
                  Publish the first one
                </Button>
              }
            />
          ) : (
            <div className="grid gap-5 sm:grid-cols-2 lg:grid-cols-3">
              {upcoming.map((event) => (
                <EventCard key={event.id} event={event} />
              ))}
            </div>
          )}
        </div>
      </section>

      {/* Value props */}
    </>
  )
}
