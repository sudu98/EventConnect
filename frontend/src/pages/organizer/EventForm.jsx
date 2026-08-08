import { useCallback, useState } from 'react'
import { useNavigate, useParams } from 'react-router-dom'
import { AlertCircle, ArrowLeft } from 'lucide-react'
import { PageHeader } from '@/layouts/DashboardLayout'
import Button from '@/components/ui/Button'
import Card, { CardBody, CardHeader } from '@/components/ui/Card'
import { FileInput, Input, Select, Textarea } from '@/components/ui/Field'
import { ErrorState, LoadingState } from '@/components/ui/States'
import { categoryApi, eventApi, venueApi } from '@/api'
import { useAsync } from '@/hooks/useAsync'
import { useAuth } from '@/hooks/useAuth'
import { useToast } from '@/hooks/useToast'
import { fromInputDateTime, toInputDateTime } from '@/lib/format'

const EMPTY = {
  title: '',
  description: '',
  categoryId: '',
  venueId: '',
  startDateTime: '',
  endDateTime: '',
  ticketLimit: '',
  basePrice: '',
}

function toFormValues(event) {
  if (!event) return EMPTY
  return {
    title: event.title ?? '',
    description: event.description ?? '',
    // The update endpoint ignores these two, so they are display-only on edit.
    categoryId: '',
    venueId: '',
    startDateTime: toInputDateTime(event.startDateTime),
    endDateTime: toInputDateTime(event.endDateTime),
    ticketLimit: event.ticketLimit ?? '',
    basePrice: event.basePrice ?? '',
  }
}

/** Loads the reference data, then hands it to the form below. */
export default function EventForm() {
  const { id } = useParams()
  const isEdit = Boolean(id)
  const { organizerId, profile, profileLoading } = useAuth()

  const load = useCallback(
    () =>
      Promise.all([
        categoryApi.list(0, 100).then((r) => r.content),
        venueApi.list(0, 100).then((r) => r.content),
        isEdit ? eventApi.getById(id) : Promise.resolve(null),
      ]).then(([categories, venues, event]) => ({ categories, venues, event })),
    [id, isEdit],
  )

  const { data, loading, error, reload } = useAsync(load)

  if (loading || profileLoading) return <LoadingState label="Loading form…" />
  if (error) return <ErrorState error={error} onRetry={reload} />

  if (!isEdit && !profile) {
    return (
      <>
        <PageHeader title="New event" />
        <ErrorState error={{ message: 'Create your business profile before publishing events.' }} />
        <Button to="/organizer/profile" className="mt-4">
          Go to business profile
        </Button>
      </>
    )
  }

  return (
    <EventFormFields
      // Remount with fresh state whenever the target event changes.
      key={id ?? 'new'}
      isEdit={isEdit}
      eventId={id}
      organizerId={organizerId}
      categories={data.categories}
      venues={data.venues}
      initial={toFormValues(data.event)}
    />
  )
}

function EventFormFields({ isEdit, eventId, organizerId, categories, venues, initial }) {
  const navigate = useNavigate()
  const toast = useToast()

  const [form, setForm] = useState(initial)
  const [eventImage, setEventImage] = useState(null)
  const [bannerImage, setBannerImage] = useState(null)
  const [submitError, setSubmitError] = useState(null)
  const [submitting, setSubmitting] = useState(false)

  const set = (key) => (e) => setForm((f) => ({ ...f, [key]: e.target.value }))

  const onSubmit = async (e) => {
    e.preventDefault()
    setSubmitError(null)

    if (new Date(form.endDateTime) <= new Date(form.startDateTime)) {
      setSubmitError('The end time must be after the start time.')
      return
    }
    if (!isEdit && (!eventImage || !bannerImage)) {
      setSubmitError('Both an event image and a banner image are required.')
      return
    }

    setSubmitting(true)
    try {
      if (isEdit) {
        // UpdateEventRequest does not accept category or venue changes.
        await eventApi.update(eventId, {
          title: form.title,
          description: form.description,
          startDateTime: fromInputDateTime(form.startDateTime),
          endDateTime: fromInputDateTime(form.endDateTime),
          ticketLimit: Number(form.ticketLimit),
          basePrice: Number(form.basePrice),
        })
        toast.success('Event updated.')
      } else {
        await eventApi.create(
          {
            organizerId,
            categoryId: Number(form.categoryId),
            venueId: Number(form.venueId),
            title: form.title,
            description: form.description,
            startDateTime: fromInputDateTime(form.startDateTime),
            endDateTime: fromInputDateTime(form.endDateTime),
            ticketLimit: Number(form.ticketLimit),
            basePrice: Number(form.basePrice),
          },
          { eventImage, bannerImage },
        )
        toast.success('Event published.')
      }
      navigate('/organizer/events')
    } catch (err) {
      setSubmitError(err.message)
    } finally {
      setSubmitting(false)
    }
  }

  return (
    <>
      <button
        type="button"
        onClick={() => navigate('/organizer/events')}
        className="mb-4 inline-flex items-center gap-1.5 text-sm font-medium text-slate-500 transition hover:text-slate-900"
      >
        <ArrowLeft className="size-4" aria-hidden="true" />
        Back to my events
      </button>

      <PageHeader
        title={isEdit ? 'Edit event' : 'Create an event'}
        description={
          isEdit
            ? 'Update the details attendees see on the event page.'
            : 'Fill in the details and publish your event to the marketplace.'
        }
      />

      <Card>
        <CardHeader title="Event details" />
        <CardBody>
          <form onSubmit={onSubmit} className="space-y-5">
            {submitError && (
              <div
                className="flex gap-2.5 rounded-lg bg-red-50 p-3 ring-1 ring-red-100"
                role="alert"
              >
                <AlertCircle className="mt-0.5 size-4.5 shrink-0 text-red-500" aria-hidden="true" />
                <p className="text-sm text-red-700">{submitError}</p>
              </div>
            )}

            <Input
              label="Title"
              value={form.title}
              onChange={set('title')}
              placeholder="Kathmandu Tech Summit 2026"
              maxLength={150}
              required
            />

            <Textarea
              label="Description"
              value={form.description}
              onChange={set('description')}
              placeholder="What is the event about, who is it for, what should attendees expect?"
              maxLength={500}
              hint={`${form.description.length}/500 characters`}
              required
            />

            {!isEdit && (
              <div className="grid gap-4 sm:grid-cols-2">
                <Select
                  label="Category"
                  placeholder="Select a category"
                  value={form.categoryId}
                  onChange={set('categoryId')}
                  options={categories.map((c) => ({ value: c.id, label: c.name }))}
                  required
                />
                <Select
                  label="Venue"
                  placeholder="Select a venue"
                  value={form.venueId}
                  onChange={set('venueId')}
                  options={venues.map((v) => ({ value: v.id, label: `${v.name} — ${v.city}` }))}
                  required
                />
              </div>
            )}

            <div className="grid gap-4 sm:grid-cols-2">
              <div className="space-y-1.5">
                <label htmlFor="start" className="block text-sm font-medium text-slate-700">
                  Starts <span className="text-red-500">*</span>
                </label>
                <input
                  id="start"
                  type="datetime-local"
                  value={form.startDateTime}
                  onChange={set('startDateTime')}
                  required
                  className="focus:border-brand-500 focus:ring-brand-100 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm focus:ring-2"
                />
              </div>
              <div className="space-y-1.5">
                <label htmlFor="end" className="block text-sm font-medium text-slate-700">
                  Ends <span className="text-red-500">*</span>
                </label>
                <input
                  id="end"
                  type="datetime-local"
                  value={form.endDateTime}
                  onChange={set('endDateTime')}
                  required
                  className="focus:border-brand-500 focus:ring-brand-100 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm focus:ring-2"
                />
              </div>
            </div>

            <div className="grid gap-4 sm:grid-cols-2">
              <Input
                label="Ticket limit"
                type="number"
                min="1"
                value={form.ticketLimit}
                onChange={set('ticketLimit')}
                placeholder="250"
                hint="Total tickets available for sale."
                required
              />
              <Input
                label="Base price (NPR)"
                type="number"
                min="1"
                step="0.01"
                value={form.basePrice}
                onChange={set('basePrice')}
                placeholder="1500"
                hint="VAT is added by the server at checkout."
                required
              />
            </div>

            {!isEdit && (
              <div className="grid gap-4 border-t border-slate-100 pt-5 sm:grid-cols-2">
                <FileInput
                  label="Event image"
                  onFile={setEventImage}
                  hint={eventImage ? eventImage.name : 'Square thumbnail, required.'}
                  required
                />
                <FileInput
                  label="Banner image"
                  onFile={setBannerImage}
                  hint={bannerImage ? bannerImage.name : 'Wide 16:9 hero image, required.'}
                  required
                />
              </div>
            )}

            {isEdit && (
              <p className="rounded-lg bg-slate-50 p-3 text-xs text-slate-500">
                Category, venue and images cannot be changed after publishing — the backend&apos;s
                update endpoint does not accept them. Delete and recreate the event to change those.
              </p>
            )}

            <div className="flex gap-2 border-t border-slate-100 pt-5">
              <Button type="submit" loading={submitting}>
                {isEdit ? 'Save changes' : 'Publish event'}
              </Button>
              <Button
                variant="secondary"
                onClick={() => navigate('/organizer/events')}
                disabled={submitting}
              >
                Cancel
              </Button>
            </div>
          </form>
        </CardBody>
      </Card>
    </>
  )
}
