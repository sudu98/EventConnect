import { useCallback, useMemo } from 'react'
import { categoryApi, eventApi, venueApi } from '@/api'
import { useAsync } from './useAsync'

const EMPTY_PAGE = { content: [], page: 0, size: 0, totalElements: 0, totalPages: 0, last: true }

/**
 * The handful of soonest upcoming events, for the home page.
 *
 * Filtering and ordering happen in the database — this used to page through the
 * whole catalogue and sort in the browser.
 */
export function useEventCatalog() {
  const load = useCallback(
    () =>
      Promise.all([
        // Over-fetch a little: the caller still drops cancelled events, and
        // asking for exactly six could leave it short.
        eventApi.search({ from: new Date().toISOString().slice(0, 19), sort: 'soonest', size: 12 }),
        categoryApi.list(0, 100),
      ]).then(([events, categories]) => ({
        events: events.content,
        categories: categories.content,
      })),
    [],
  )

  const { data, loading, error, reload } = useAsync(load)

  return {
    events: data?.events ?? [],
    categories: data?.categories ?? [],
    loading,
    error,
    reload,
  }
}

/** Category and city options for the browse filters. Fetched once. */
export function useEventFilterOptions() {
  const load = useCallback(
    () =>
      Promise.all([categoryApi.list(0, 100), venueApi.list(0, 100)]).then(
        ([categories, venues]) => ({ categories: categories.content, venues: venues.content }),
      ),
    [],
  )

  const { data, loading, error } = useAsync(load)

  // Venue.city is a real column, so this is exact — the previous version guessed
  // a city from the last comma-separated chunk of the address.
  const cities = useMemo(() => {
    const set = new Set((data?.venues ?? []).map((v) => v.city).filter(Boolean))
    return [...set].sort()
  }, [data])

  return { categories: data?.categories ?? [], cities, loading, error }
}

/**
 * One page of catalogue results straight from the server.
 *
 * `query` is the full set of filters plus sort/page/size. It is compared by
 * value, so callers can rebuild the object every render.
 */
export function useEventSearch(query) {
  const key = JSON.stringify(query)

  const load = useCallback(
    () => eventApi.search(query),
    // eslint-disable-next-line react-hooks/exhaustive-deps
    [key],
  )

  const { data, loading, error, reload } = useAsync(load, [key])

  return { result: data ?? EMPTY_PAGE, loading, error, reload }
}
