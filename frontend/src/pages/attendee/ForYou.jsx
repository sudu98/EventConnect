import { useCallback } from 'react'
import { Link } from 'react-router-dom'
import { CalendarDays, MapPin, Sparkles, Star } from 'lucide-react'
import Badge from '@/components/ui/Badge'
import Button from '@/components/ui/Button'
import Card from '@/components/ui/Card'
import StarRating from '@/components/StarRating'
import { EmptyState, ErrorState, LoadingState } from '@/components/ui/States'
import { recommendationApi } from '@/api'
import { useAsync } from '@/hooks/useAsync'
import { useAuth } from '@/hooks/useAuth'
import { formatDateTime, formatMoney } from '@/lib/format'

/**
 * How each score was arrived at. Mirrors RecommendationStrategy on the backend.
 *
 * <p>Surfacing this matters: a prediction drawn from a real neighbourhood and
 * one drawn from a popularity fallback look identical as a number, and only the
 * first is actually about you.
 */
const STRATEGY = {
  HYBRID_CF: { label: 'Attendees like you + your history', tone: 'brand' },
  USER_BASED_CF: { label: 'Attendees like you', tone: 'brand' },
  ITEM_BASED_CF: { label: 'Events like ones you rated', tone: 'brand' },
  CATEGORY_AFFINITY: { label: 'Your taste in this category', tone: 'green' },
  ORGANIZER_AFFINITY: { label: 'Your taste in this organizer', tone: 'green' },
  CATEGORY_POPULARITY: { label: 'Popular in this category', tone: 'amber' },
  GLOBAL_POPULARITY: { label: 'Community favourite', tone: 'slate' },
}

export default function ForYou() {
  const { attendeeId, profileLoading } = useAuth()

  const load = useCallback(async () => {
    if (!attendeeId) return []
    return recommendationApi.forMe(12)
  }, [attendeeId])

  const { data, loading, error, reload } = useAsync(load)

  if (profileLoading || loading) return <LoadingState label="Working out what you'll like…" />

  if (!attendeeId) {
    return (
      <div className="mx-auto max-w-3xl px-4 py-10">
        <EmptyState
          icon={Sparkles}
          title="Complete your profile first"
          description="We need your attendee details before we can recommend anything."
          action={<Button to="/my/profile/setup">Complete profile</Button>}
        />
      </div>
    )
  }

  const rows = data ?? []
  const personalised = rows.filter((r) => !r.strategy.endsWith('POPULARITY')).length

  return (
    <div className="mx-auto max-w-6xl px-4 py-8 sm:px-6 lg:px-8">
      <div className="flex flex-wrap items-end justify-between gap-3">
        <div>
          <h1 className="flex items-center gap-2 text-2xl font-bold tracking-tight text-slate-900">
            <Sparkles className="text-brand-600 size-6" aria-hidden="true" />
            For you
          </h1>
          <p className="mt-1 text-sm text-slate-500">
            Upcoming events ranked by what attendees with tastes like yours enjoyed.
          </p>
        </div>
        <Button variant="secondary" size="sm" to="/my/ratings">
          <Star className="size-3.5" aria-hidden="true" />
          Rate more events
        </Button>
      </div>

      {rows.length > 0 && personalised === 0 && (
        <p
          className="mt-5 rounded-lg bg-amber-50 px-4 py-3 text-sm text-amber-800 ring-1 ring-amber-200"
          data-testid="cold-start-notice"
        >
          These are community favourites, not personal picks — rate a few events you've attended and
          this page starts working from your own taste.
        </p>
      )}

      <div className="mt-6">
        {error ? (
          <ErrorState error={error} onRetry={reload} />
        ) : rows.length === 0 ? (
          <EmptyState
            icon={Sparkles}
            title="Nothing to recommend yet"
            description="There are no upcoming events you haven't already booked."
            action={<Button to="/events">Browse events</Button>}
          />
        ) : (
          <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
            {rows.map((row) => (
              <RecommendationCard key={row.event.id} row={row} />
            ))}
          </div>
        )}
      </div>
    </div>
  )
}

function RecommendationCard({ row }) {
  const { event, predictedRating, confidence, strategy, reason } = row
  const meta = STRATEGY[strategy] ?? { label: strategy, tone: 'slate' }
  const confidencePct = Math.round((confidence ?? 0) * 100)

  return (
    <Card
      className="flex flex-col overflow-hidden transition hover:-translate-y-0.5 hover:shadow-lg"
      data-testid="recommendation-card"
      data-event-id={event.id}
      data-strategy={strategy}
      data-category={event.categoryName}
      data-predicted={predictedRating}
    >
      <Link to={`/events/${event.id}`} className="block aspect-16/9 overflow-hidden bg-slate-100">
        {event.bannerImageUrl && (
          <img src={event.bannerImageUrl} alt="" loading="lazy" className="size-full object-cover" />
        )}
      </Link>

      <div className="flex flex-1 flex-col p-4">
        <span className="text-brand-600 text-xs font-semibold tracking-wide uppercase">
          {event.categoryName}
        </span>
        <h3 className="mt-1 line-clamp-2 font-semibold text-slate-900">
          <Link to={`/events/${event.id}`} className="hover:text-brand-700">
            {event.title}
          </Link>
        </h3>

        <div className="mt-3 space-y-1.5 text-sm text-slate-500">
          <p className="flex items-center gap-1.5">
            <CalendarDays className="size-4 shrink-0" aria-hidden="true" />
            <span className="truncate">{formatDateTime(event.startDateTime)}</span>
          </p>
          <p className="flex items-center gap-1.5">
            <MapPin className="size-4 shrink-0" aria-hidden="true" />
            <span className="truncate">{event.venueName ?? 'Venue to be announced'}</span>
          </p>
        </div>

        <div className="mt-4 rounded-lg bg-slate-50 p-3 ring-1 ring-slate-100">
          <div className="flex items-center justify-between gap-2">
            <StarRating value={Math.round(predictedRating)} size="sm" label={`Predicted ${predictedRating} of 5`} />
            <span className="text-sm font-semibold text-slate-900" data-testid="predicted-rating">
              {predictedRating}/5
            </span>
          </div>

          <p className="mt-2 text-xs text-slate-600">{reason}</p>

          <div className="mt-3 flex items-center gap-2">
            <Badge tone={meta.tone} className="shrink-0">
              {meta.label}
            </Badge>
            {/* Confidence is evidence, not enthusiasm — a high score from two
                loose neighbours should not look like a sure thing. */}
            <span
              className="ml-auto shrink-0 text-[11px] text-slate-400"
              title="How much evidence stands behind this prediction"
            >
              {confidencePct}% confidence
            </span>
          </div>
        </div>

        <div className="mt-4 flex items-end justify-between border-t border-slate-100 pt-3">
          <p className="font-semibold text-slate-900">{formatMoney(event.basePrice)}</p>
          <Link to={`/events/${event.id}`} className="text-brand-600 text-sm font-medium">
            View details →
          </Link>
        </div>
      </div>
    </Card>
  )
}
