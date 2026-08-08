import { useCallback, useState } from 'react'
import { Link } from 'react-router-dom'
import { CalendarCheck, Star } from 'lucide-react'
import Badge from '@/components/ui/Badge'
import Button from '@/components/ui/Button'
import Card from '@/components/ui/Card'
import StarRating from '@/components/StarRating'
import { EmptyState, ErrorState, LoadingState } from '@/components/ui/States'
import { bookingApi, eventApi, ratingApi } from '@/api'
import { useAsync } from '@/hooks/useAsync'
import { useAuth } from '@/hooks/useAuth'
import { useToast } from '@/hooks/useToast'
import { formatDateTime } from '@/lib/format'

/**
 * The events this attendee actually went to, each with a star control.
 *
 * <p>Only confirmed bookings on events that have already started appear here,
 * mirroring the rule the backend enforces — showing a form that the API would
 * reject would be a worse experience than not showing it at all.
 */
export default function RateEvents() {
  const { attendeeId, profileLoading } = useAuth()
  const toast = useToast()
  const [drafts, setDrafts] = useState({})
  const [busy, setBusy] = useState(null)

  const load = useCallback(async () => {
    if (!attendeeId) return { items: [] }

    // GET /bookings is not scoped to the caller, so filter client-side — the
    // same workaround MyBookings uses.
    const all = []
    for (let page = 0; page < 10; page += 1) {
      const res = await bookingApi.list(page, 100)
      all.push(...res.content)
      if (res.last) break
    }

    const attendedIds = [
      ...new Set(
        all
          .filter((b) => b.attendeeId === attendeeId && b.bookingStatus === 'CONFIRMED')
          .map((b) => b.eventId),
      ),
    ]

    const events = await Promise.all(
      attendedIds.map((id) => eventApi.getById(id).catch(() => null)),
    )
    const mine = await ratingApi.mine()
    const ratingByEvent = Object.fromEntries(mine.content.map((r) => [r.eventId, r]))

    const now = Date.now()
    const items = events
      .filter(
        (e) =>
          e &&
          new Date(e.startDateTime).getTime() <= now &&
          // Mirrors UNRATABLE_STATUSES on the backend — an event that was
          // called off or never published has no experience to rate, and
          // offering the form anyway would just earn a 403 on submit.
          !['DRAFT', 'CANCELLED', 'CLOSED'].includes(e.status),
      )
      .sort((a, b) => new Date(b.startDateTime) - new Date(a.startDateTime))
      .map((event) => ({ event, rating: ratingByEvent[event.id] ?? null }))

    return { items }
  }, [attendeeId])

  const { data, loading, error, reload } = useAsync(load)

  const draftFor = (item) => ({
    score: drafts[item.event.id]?.score ?? item.rating?.score ?? 0,
    review: drafts[item.event.id]?.review ?? item.rating?.review ?? '',
  })

  const setDraft = (eventId, patch) =>
    setDrafts((prev) => ({ ...prev, [eventId]: { ...prev[eventId], ...patch } }))

  const save = async (item) => {
    const draft = draftFor(item)
    if (!draft.score) {
      toast.error('Pick a star rating first.')
      return
    }

    setBusy(item.event.id)
    try {
      if (item.rating) {
        await ratingApi.update(item.rating.id, { score: draft.score, review: draft.review })
        toast.success('Rating updated.')
      } else {
        await ratingApi.rate(item.event.id, draft.score, draft.review)
        toast.success('Thanks — your rating is in.')
      }
      setDrafts((prev) => {
        const next = { ...prev }
        delete next[item.event.id]
        return next
      })
      reload()
    } catch (err) {
      toast.error(err.message)
    } finally {
      setBusy(null)
    }
  }

  const remove = async (item) => {
    setBusy(item.event.id)
    try {
      await ratingApi.remove(item.rating.id)
      toast.success('Rating removed.')
      reload()
    } catch (err) {
      toast.error(err.message)
    } finally {
      setBusy(null)
    }
  }

  if (profileLoading || loading) return <LoadingState label="Loading events you attended…" />

  if (!attendeeId) {
    return (
      <div className="mx-auto max-w-3xl px-4 py-10">
        <EmptyState
          icon={Star}
          title="Complete your profile first"
          description="We need your attendee details before you can rate events."
          action={<Button to="/my/profile/setup">Complete profile</Button>}
        />
      </div>
    )
  }

  const items = data?.items ?? []

  return (
    <div className="mx-auto max-w-4xl px-4 py-8 sm:px-6 lg:px-8">
      <h1 className="text-2xl font-bold tracking-tight text-slate-900">Rate your events</h1>
      <p className="mt-1 text-sm text-slate-500">
        Your ratings train the recommendations on{' '}
        <Link to="/my/for-you" className="text-brand-700 font-medium hover:underline">
          For you
        </Link>
        . Only events you attended can be rated.
      </p>

      <div className="mt-6 space-y-4">
        {error ? (
          <ErrorState error={error} onRetry={reload} />
        ) : items.length === 0 ? (
          <EmptyState
            icon={CalendarCheck}
            title="Nothing to rate yet"
            description="Once you've attended an event you booked, it will appear here."
            action={<Button to="/events">Browse events</Button>}
          />
        ) : (
          items.map((item) => {
            const draft = draftFor(item)
            const saving = busy === item.event.id
            return (
              <Card
                key={item.event.id}
                className="p-4 sm:p-5"
                data-testid={`rate-card-${item.event.id}`}
              >
                <div className="flex flex-wrap items-start justify-between gap-3">
                  <div className="min-w-0">
                    <div className="flex items-center gap-2">
                      {item.event.categoryName && (
                        <span className="text-brand-600 text-xs font-semibold tracking-wide uppercase">
                          {item.event.categoryName}
                        </span>
                      )}
                      {item.rating && <Badge tone="green">Rated</Badge>}
                    </div>
                    <h2 className="mt-1 font-semibold text-slate-900">
                      <Link to={`/events/${item.event.id}`} className="hover:text-brand-700">
                        {item.event.title}
                      </Link>
                    </h2>
                    <p className="mt-0.5 text-sm text-slate-500">
                      {formatDateTime(item.event.startDateTime)}
                    </p>
                  </div>

                  <StarRating
                    value={draft.score}
                    size="lg"
                    disabled={saving}
                    label={`Your rating for ${item.event.title}`}
                    onChange={(score) => setDraft(item.event.id, { score })}
                  />
                </div>

                <textarea
                  rows={2}
                  value={draft.review}
                  disabled={saving}
                  placeholder="Add a short review (optional)"
                  aria-label={`Review for ${item.event.title}`}
                  onChange={(e) => setDraft(item.event.id, { review: e.target.value })}
                  className="focus:ring-brand-500 mt-4 w-full resize-y rounded-lg px-3 py-2 text-sm ring-1 ring-slate-300 focus:ring-2 focus:outline-none"
                />

                <div className="mt-3 flex items-center justify-end gap-2">
                  {item.rating && (
                    <Button
                      size="sm"
                      variant="ghost"
                      loading={saving}
                      onClick={() => remove(item)}
                      data-testid={`delete-rating-${item.event.id}`}
                    >
                      Remove
                    </Button>
                  )}
                  <Button
                    size="sm"
                    loading={saving}
                    onClick={() => save(item)}
                    data-testid={`save-rating-${item.event.id}`}
                  >
                    {item.rating ? 'Update rating' : 'Submit rating'}
                  </Button>
                </div>
              </Card>
            )
          })
        )}
      </div>
    </div>
  )
}
