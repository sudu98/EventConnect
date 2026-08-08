import { useCallback } from 'react'
import { bookingApi, eventApi } from '@/api'
import { useAsync } from './useAsync'
import { useAuth } from './useAuth'

async function loadAll(fetchPage, maxPages = 10) {
  const all = []
  for (let page = 0; page < maxPages; page += 1) {
    const res = await fetchPage(page)
    all.push(...res.content)
    if (res.last) break
  }
  return all
}

/**
 * The events endpoint has no organizer filter, so pull the catalogue and scope
 * it here. Bookings are likewise unscoped server-side and get narrowed to the
 * organizer's own events.
 */
export function useOrganizerData(organizerId) {
  // The organizer profile resolves separately from this fetch, so the hook has
  // to know whether it is still pending — see the loading calculation below.
  const { profileLoading } = useAuth()

  const load = useCallback(async () => {
    if (!organizerId) return { forId: null, events: [], bookings: [] }

    const events = (await loadAll((p) => eventApi.list(p, 50), 6)).filter(
      (e) => e.organizerId === organizerId,
    )

    const eventIds = new Set(events.map((e) => e.id))
    const bookings = (await loadAll((p) => bookingApi.list(p, 100), 10)).filter((b) =>
      eventIds.has(b.eventId),
    )

    return { forId: organizerId, events, bookings }
  }, [organizerId])

  const { data, loading, error, reload } = useAsync(load)

  // The first run happens before organizerId is known and returns nothing, and
  // useAsync leaves `loading` false while the follow-up run is in flight — so
  // without these two guards the page renders "no events yet" over real data.
  // Guarded by !error: a failed fetch leaves data null, which would otherwise
  // look like "still waiting" forever and hide the error state from the user.
  const awaitingRefetch = !error && Boolean(organizerId) && data?.forId !== organizerId

  return {
    events: data?.events ?? [],
    bookings: data?.bookings ?? [],
    loading: (loading || profileLoading || awaitingRefetch) && !error,
    error,
    reload,
  }
}
