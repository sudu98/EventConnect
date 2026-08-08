# EventConnect — Frontend

React 19 + Vite + Tailwind CSS v4 client for the EventConnect Spring Boot backend.

## Running it

```bash
npm install
npm run dev      # http://localhost:4200
```

The dev server runs on **port 4200** deliberately — it matches `esewa.redirect-url` and
`app.websocket.allowed-origins` in the backend's `application.properties`, so no server-side
config change is needed. `/api/*` is proxied to `http://localhost:8080`, which keeps the browser
same-origin in development.

Start the backend first (`./gradlew bootRun` from the repo root). If it is not running, every page
shows "Cannot reach the server" rather than failing silently.

For a deployed backend, copy `.env.example` to `.env` and set `VITE_API_BASE_URL`.

```bash
npm run build    # production bundle into dist/
npm run lint     # eslint, currently clean
```

## Structure

```
src/
  api/index.js        one module per backend controller
  lib/
    apiClient.js      axios instance, JWT interceptor, ApiResponse unwrapping, error normalising
    constants.js      mirrors the backend enums
    format.js         money / date / LocalDateTime helpers
    routes.js         role → landing page
  context/            AuthProvider (session + role profile), ToastProvider
  hooks/              useAuth, useToast, useAsync, useEventCatalog, useOrganizerData
  components/ui/      Button, Field, Card, Badge, Modal, Table, States
  components/         Navbar, Footer, EventCard, QrCode, ChatWidget, NotificationBell, StatCard
  layouts/            PublicLayout (marketing + attendee), DashboardLayout (admin + organizer)
  pages/              public · auth · attendee · organizer · admin
```

## Routes

| Route | Access | What it does |
| --- | --- | --- |
| `/` | public | Hero, category strip, upcoming events |
| `/events`, `/events/:id` | public | Browse + filter, event detail with booking panel |
| `/login`, `/register` | public | Sign in; sign up as attendee or organizer |
| `/my/profile/setup` | attendee | Creates the AttendeeProfile required for booking |
| `/checkout/:bookingId` | attendee | Order summary → eSewa deeplink |
| `/payment/result` | signed in | eSewa redirect target; polls the status endpoint |
| `/my/bookings`, `/my/tickets` | attendee | Bookings with pay/cancel; tickets with QR codes |
| `/organizer` | organizer | Overview, events CRUD, bookings, check-in, business profile |
| `/admin` | admin | Overview, users, organizer approval, categories, venues, payments |

## Backend gaps this frontend works around

These are frontend compromises for missing API capability. Each one is cheap to remove once the
backend grows the endpoint, and each is marked with a comment at the call site.

1. **No `/me` endpoints.** `AuthResponse` returns a `userId`, but bookings need the
   `AttendeeProfile.id` and events need the `Organizer.id`. `AuthContext` resolves these by paging
   `/attendee-profiles` and `/organizer/all-organizers` and matching on `userId`.
   *Fix: add `GET /attendee-profiles/me` and `GET /organizer/me`.*

2. **`GET /bookings` is not scoped to the caller.** It returns every booking on the platform to any
   authenticated attendee or organizer. "My bookings" and the organizer's booking table filter
   client-side, but **the data still leaves the server** — this is a real authorization bug, not
   just a UX one. *Fix: scope the query to the authenticated principal.*

3. **No event search or filter parameters.** `/events` only takes `page` and `size` (max 50). The
   browse page pulls the catalogue once and filters by keyword, category, location, date and status
   in the browser, which will not scale past a few hundred events.
   *Fix: add `GET /events/search`.*

4. **No organizer filter on events.** The organizer console fetches all events and narrows by
   `organizerId` client-side. *Fix: accept an `organizerId` query parameter.*

5. **`UpdateEventRequest` omits category, venue and images.** The edit form disables those fields
   and says so rather than silently dropping the change.

6. **No analytics endpoints.** Dashboard figures (revenue, tickets sold, upcoming counts) are
   derived in the browser from the booking list, so they only cover the pages fetched.

7. **No forgot-password endpoint.** `ForgotPasswordService` is an empty stub, so the sign-in screen
   has no reset link.

8. **QR codes are generated client-side.** The backend encodes `ticketNumber` into the QR it emails
   but exposes no image endpoint. `components/QrCode.jsx` encodes the same value, so the codes are
   interchangeable at check-in.

## Note on the midterm report

The report's tools table lists *HTML, CSS & JavaScript* with *MySQL*. This client is React + Vite +
Tailwind against *PostgreSQL (Supabase)*. Worth correcting in the final report.
