import { useEffect, useMemo, useState } from 'react'
import { useSearchParams } from 'react-router-dom'
import { CalendarSearch, RotateCcw, Search, SlidersHorizontal } from 'lucide-react'
import Button from '@/components/ui/Button'
import EventCard from '@/components/EventCard'
import { Select } from '@/components/ui/Field'
import { EmptyState, ErrorState, Skeleton } from '@/components/ui/States'
import { Pagination } from '@/components/ui/Table'
import { useEventFilterOptions, useEventSearch } from '@/hooks/useEventCatalog'
import { EVENT_STATUS, PAGE_SIZE } from '@/lib/constants'

const SORTS = [
  { value: 'soonest', label: 'Date: soonest first' },
  { value: 'latest', label: 'Date: latest first' },
  { value: 'price-asc', label: 'Price: low to high' },
  { value: 'price-desc', label: 'Price: high to low' },
]

/** Typing should not fire a request per keystroke now that search hits the API. */
const SEARCH_DEBOUNCE_MS = 300

export default function Events() {
  const { categories, cities } = useEventFilterOptions()
  const [params, setParams] = useSearchParams()

  const [filters, setFilters] = useState(() => ({
    query: params.get('q') ?? '',
    category: params.get('category') ?? '',
    city: params.get('city') ?? '',
    from: params.get('from') ?? '',
    to: params.get('to') ?? '',
    status: params.get('status') ?? '',
  }))
  const [sort, setSort] = useState('soonest')
  const [page, setPage] = useState(0)
  const [showFilters, setShowFilters] = useState(false)
  const [debouncedQuery, setDebouncedQuery] = useState(filters.query)

  useEffect(() => {
    const id = setTimeout(() => setDebouncedQuery(filters.query), SEARCH_DEBOUNCE_MS)
    return () => clearTimeout(id)
  }, [filters.query])

  // Mirror the active filters into the URL so results stay shareable.
  useEffect(() => {
    const next = {}
    if (filters.query) next.q = filters.query
    if (filters.category) next.category = filters.category
    if (filters.city) next.city = filters.city
    if (filters.from) next.from = filters.from
    if (filters.to) next.to = filters.to
    if (filters.status) next.status = filters.status
    setParams(next, { replace: true })
  }, [filters, setParams])

  // The URL carries a category *name* (that is what the home page links to), but
  // the API filters by id — so resolve it once the category list has loaded.
  const categoryId = useMemo(
    () => categories.find((c) => c.name === filters.category)?.id,
    [categories, filters.category],
  )

  const query = useMemo(
    () => ({
      search: debouncedQuery.trim() || undefined,
      categoryId,
      city: filters.city || undefined,
      status: filters.status || undefined,
      // Date inputs give a day; widen each end to cover the whole day.
      from: filters.from ? `${filters.from}T00:00:00` : undefined,
      to: filters.to ? `${filters.to}T23:59:59` : undefined,
      sort,
      page,
      size: PAGE_SIZE,
    }),
    [debouncedQuery, categoryId, filters.city, filters.status, filters.from, filters.to, sort, page],
  )

  const { result, loading, error, reload } = useEventSearch(query)

  // Any filter change invalidates the current page, so reset it alongside.
  const set = (key) => (e) => {
    const { value } = e.target
    setFilters((f) => ({ ...f, [key]: value }))
    setPage(0)
  }
  const activeCount = Object.values(filters).filter(Boolean).length
  const reset = () => {
    setFilters({ query: '', category: '', city: '', from: '', to: '', status: '' })
    setPage(0)
  }

  return (
    <div className="mx-auto max-w-7xl px-4 py-10 sm:px-6 lg:px-8">
      <header>
        <h1 className="text-2xl font-bold tracking-tight text-slate-900 sm:text-3xl">
          Browse events
        </h1>
        <p className="mt-1 text-sm text-slate-500">
          Search by keyword, then narrow by category, location and date.
        </p>
      </header>

      {/* Search + filters */}
      <div className="mt-6 rounded-xl bg-white p-4 ring-1 ring-slate-200">
        <div className="flex flex-wrap gap-3">
          <div className="relative min-w-56 flex-1">
            <Search
              className="pointer-events-none absolute top-1/2 left-3 size-4.5 -translate-y-1/2 text-slate-400"
              aria-hidden="true"
            />
            <input
              value={filters.query}
              onChange={set('query')}
              placeholder="Search events by title or description…"
              aria-label="Search events"
              className="focus:border-brand-500 focus:ring-brand-100 h-10 w-full rounded-lg border border-slate-300 pr-3 pl-10 text-sm focus:ring-2"
            />
          </div>

          <Button
            variant="secondary"
            onClick={() => setShowFilters((v) => !v)}
            aria-expanded={showFilters}
          >
            <SlidersHorizontal className="size-4" aria-hidden="true" />
            Filters
            {activeCount > 0 && (
              <span className="bg-brand-600 ml-0.5 grid size-5 place-items-center rounded-full text-[11px] font-semibold text-white">
                {activeCount}
              </span>
            )}
          </Button>

          <select
            value={sort}
            onChange={(e) => {
              setSort(e.target.value)
              setPage(0)
            }}
            aria-label="Sort events"
            className="focus:border-brand-500 h-10 rounded-lg border border-slate-300 bg-white px-3 text-sm text-slate-700"
          >
            {SORTS.map((s) => (
              <option key={s.value} value={s.value}>
                {s.label}
              </option>
            ))}
          </select>
        </div>

        {showFilters && (
          <div className="animate-fade-in-up mt-4 grid gap-3 border-t border-slate-100 pt-4 sm:grid-cols-2 lg:grid-cols-5">
            <Select
              label="Category"
              placeholder="All categories"
              value={filters.category}
              onChange={set('category')}
              options={categories.map((c) => c.name)}
            />
            <Select
              label="Location"
              placeholder="Anywhere"
              value={filters.city}
              onChange={set('city')}
              options={cities}
            />
            <div className="space-y-1.5">
              <label htmlFor="from" className="block text-sm font-medium text-slate-700">
                From
              </label>
              <input
                id="from"
                type="date"
                value={filters.from}
                onChange={set('from')}
                className="focus:border-brand-500 focus:ring-brand-100 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm focus:ring-2"
              />
            </div>
            <div className="space-y-1.5">
              <label htmlFor="to" className="block text-sm font-medium text-slate-700">
                To
              </label>
              <input
                id="to"
                type="date"
                value={filters.to}
                onChange={set('to')}
                className="focus:border-brand-500 focus:ring-brand-100 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm focus:ring-2"
              />
            </div>
            <Select
              label="Status"
              placeholder="Any status"
              value={filters.status}
              onChange={set('status')}
              options={EVENT_STATUS}
            />
          </div>
        )}

        {activeCount > 0 && (
          <div className="mt-3 flex items-center justify-between border-t border-slate-100 pt-3">
            <p className="text-sm text-slate-500">
              {result.totalElements} {result.totalElements === 1 ? 'event' : 'events'} found
            </p>
            <Button variant="ghost" size="sm" onClick={reset}>
              <RotateCcw className="size-3.5" aria-hidden="true" />
              Clear filters
            </Button>
          </div>
        )}
      </div>

      {/* Results */}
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
        ) : result.content.length === 0 ? (
          <EmptyState
            icon={CalendarSearch}
            title="No events match your search"
            description="Try removing a filter or searching for something broader."
            action={
              activeCount > 0 && (
                <Button variant="secondary" size="sm" onClick={reset}>
                  Clear filters
                </Button>
              )
            }
          />
        ) : (
          <>
            <div className="grid gap-5 sm:grid-cols-2 lg:grid-cols-3">
              {result.content.map((event) => (
                <EventCard key={event.id} event={event} />
              ))}
            </div>
            <Pagination
              page={result.page}
              totalPages={result.totalPages}
              totalElements={result.totalElements}
              onChange={setPage}
              className="mt-6"
            />
          </>
        )}
      </div>
    </div>
  )
}
