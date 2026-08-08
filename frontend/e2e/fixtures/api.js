import { test as base, expect } from '@playwright/test'
import * as db from './data'
import { SESSION_KEY, TOKEN_KEY } from './constants'

/**
 * Intercepts every /api/v1 call so tests run against fixed data and never
 * touch the team's Supabase database.
 *
 * Routes are matched in order, so `overrides` passed by a test win over the
 * defaults below.
 */
function defaultRoutes() {
  return [
    // auth
    ['POST', /\/auth\/login$/, async (route) => {
      const body = route.request().postDataJSON() ?? {}
      const session = Object.values(db.SESSIONS).find((s) => s.email === body.email)
      if (!session || body.password !== 'Password123!') {
        return json(route, 401, db.fail(401, 'Invalid email or password'))
      }
      return json(route, 200, db.ok(session))
    }],
    ['POST', /\/auth\/register$/, (route) =>
      json(route, 201, db.ok({ userId: 40, email: 'new@test.com', role: 'ATTENDEE', message: 'ok' }))],

    // reference data
    ['GET', /\/events\/\d+$/, (route) => {
      const id = Number(route.request().url().match(/\/events\/(\d+)/)[1])
      const event = db.EVENTS.find((e) => e.id === id)
      return event
        ? json(route, 200, db.ok(event))
        : json(route, 404, db.fail(404, `Event not found with id: ${id}`))
    }],
    ['GET', /\/events(\?|$)/, (route) => json(route, 200, db.ok(searchEvents(route.request().url())))],
    ['GET', /\/category\/get-all/, (route) => json(route, 200, db.ok(db.page(db.CATEGORIES)))],
    ['GET', /\/venue\/get-all/, (route) => json(route, 200, db.ok(db.page(db.VENUES)))],

    // profiles
    ['GET', /\/attendee-profiles(\?|$)/, (route) =>
      json(route, 200, db.ok(db.page([db.ATTENDEE_PROFILE])))],
    ['POST', /\/attendee-profiles$/, (route) => json(route, 201, db.ok(db.ATTENDEE_PROFILE))],
    ['GET', /\/organizer\/all-organizers/, (route) =>
      json(route, 200, db.ok(db.page([db.ORGANIZER_PROFILE, db.PENDING_ORGANIZER])))],

    // bookings
    ['POST', /\/bookings\/\d+\/cancel$/, (route) =>
      json(route, 200, db.ok({ ...db.BOOKING_PENDING, bookingStatus: 'CANCELLED' }))],
    ['POST', /\/bookings$/, (route) => json(route, 201, db.ok(db.BOOKING_PENDING))],
    ['GET', /\/bookings\/\d+$/, (route) => {
      const id = Number(route.request().url().match(/\/bookings\/(\d+)/)[1])
      const booking = db.BOOKINGS.find((b) => b.id === id)
      return booking
        ? json(route, 200, db.ok(booking))
        : json(route, 404, db.fail(404, 'Booking not found'))
    }],
    ['GET', /\/bookings(\?|$)/, (route) => json(route, 200, db.ok(db.page(db.BOOKINGS)))],

    // payments
    ['POST', /\/payments\/esewa\/initiate$/, (route) =>
      json(route, 201, db.ok(db.PAYMENT_INITIATED))],
    ['GET', /\/payments\/esewa\/status\//, (route) => json(route, 200, db.ok(db.PAYMENT_SUCCESS))],
    ['GET', /\/payments\/all/, (route) =>
      json(route, 200, db.ok(db.page([db.PAYMENT_SUCCESS])))],

    // tickets
    ['GET', /\/tickets\/attendee\/\d+/, (route) => json(route, 200, db.ok(db.page(db.TICKETS)))],
    ['GET', /\/tickets\/event\/\d+\/checked-in/, (route) => json(route, 200, db.ok([]))],
    ['POST', /\/tickets\/[^/]+\/check-in$/, (route) =>
      json(route, 200, db.ok({ ...db.TICKETS[0], ticketStatus: 'CHECKED_IN', checkedInAt: '2026-08-06T10:00:00' }))],

    // admin
    ['GET', /\/user\/admin\/get-users/, (route) => json(route, 200, db.ok(db.page(db.USERS)))],
    ['POST', /\/user\/admin\/update-user\/\d+/, (route) => json(route, 200, db.USERS[0])],
    ['PATCH', /\/organizer\/admin\/organizers\/\d+\/status/, (route) =>
      json(route, 200, db.ok({ ...db.PENDING_ORGANIZER, organizerStatus: 'ACTIVE' }))],

    // notifications
    ['GET', /\/notifications\/user\/\d+\/unread-count/, (route) => json(route, 200, db.ok(1))],
    ['GET', /\/notifications\/user\/\d+(\?|$)/, (route) =>
      json(route, 200, db.ok(db.page(db.NOTIFICATIONS)))],
    ['PATCH', /\/notifications\/user\/\d+\/read-all/, (route) => json(route, 200, db.ok(null))],

    // chatbot
    ['POST', /\/chat$/, (route) =>
      json(route, 200, db.ok({ reply: 'You can browse events from the Events page.' }))],
  ]
}

/**
 * Mirrors the backend's `GET /events` catalogue query so the browse filters
 * are exercised for real rather than always seeing the full list.
 * Params: search, categoryId, city, status, from, to, sort, page, size.
 */
function searchEvents(url) {
  const q = new URL(url).searchParams
  const cityOf = (event) => db.VENUES.find((v) => v.name === event.venueName)?.city
  const idOf = (event) => db.CATEGORIES.find((c) => c.name === event.categoryName)?.id

  let rows = db.EVENTS.filter((e) => {
    const search = q.get('search')?.toLowerCase()
    if (search && !`${e.title} ${e.description}`.toLowerCase().includes(search)) return false
    if (q.get('categoryId') && idOf(e) !== Number(q.get('categoryId'))) return false
    if (q.get('city') && cityOf(e) !== q.get('city')) return false
    if (q.get('status') && e.status !== q.get('status')) return false

    const start = new Date(e.startDateTime).getTime()
    if (q.get('from') && start < new Date(q.get('from')).getTime()) return false
    if (q.get('to') && start > new Date(q.get('to')).getTime()) return false
    return true
  })

  const sort = q.get('sort') ?? 'soonest'
  rows = [...rows].sort((a, b) => {
    if (sort === 'price-asc') return Number(a.basePrice) - Number(b.basePrice)
    if (sort === 'price-desc') return Number(b.basePrice) - Number(a.basePrice)
    const diff = new Date(a.startDateTime) - new Date(b.startDateTime)
    return sort === 'latest' ? -diff : diff
  })

  const size = Number(q.get('size') ?? 10)
  const pageNo = Number(q.get('page') ?? 0)
  const slice = rows.slice(pageNo * size, pageNo * size + size)

  return {
    content: slice,
    page: pageNo,
    size,
    totalElements: rows.length,
    totalPages: Math.max(1, Math.ceil(rows.length / size)),
    last: (pageNo + 1) * size >= rows.length,
  }
}

function json(route, status, body) {
  return route.fulfill({
    status,
    contentType: 'application/json',
    body: JSON.stringify(body),
  })
}

export async function mockApi(page, overrides = []) {
  const routes = [...overrides, ...defaultRoutes()]

  await page.route('**/api/v1/**', async (route) => {
    const method = route.request().method()
    const url = route.request().url()

    if (method === 'OPTIONS') return route.fulfill({ status: 200, body: '' })

    for (const [routeMethod, pattern, handler] of routes) {
      if (routeMethod === method && pattern.test(url)) return handler(route)
    }

    // Anything unmocked is a test bug — fail loudly rather than hang.
    return json(route, 501, db.fail(501, `Unmocked request: ${method} ${url}`))
  })
}

/** Seeds a signed-in session before the app boots. */
export async function signIn(page, role) {
  const auth = db.SESSIONS[role]
  await page.addInitScript(
    ([tokenKey, sessionKey, token, session]) => {
      localStorage.setItem(tokenKey, token)
      localStorage.setItem(sessionKey, JSON.stringify(session))
    },
    [
      TOKEN_KEY,
      SESSION_KEY,
      auth.accessToken,
      {
        userId: auth.userId,
        email: auth.email,
        role: auth.role,
        expiresAt: Date.now() + auth.expiresIn,
      },
    ],
  )
}

/** Every test gets API mocking; opt into a session with signIn(). */
export const test = base.extend({
  page: async ({ page }, use) => {
    await mockApi(page)
    await use(page)
  },
})

export { expect, db }
