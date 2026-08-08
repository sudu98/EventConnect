import { test, expect } from '@playwright/test'
import { readFileSync } from 'node:fs'
import { fileURLToPath } from 'node:url'
import { dirname, join } from 'node:path'

const here = dirname(fileURLToPath(import.meta.url))
const ids = JSON.parse(readFileSync(join(here, 'demo-ids.json'), 'utf8'))

const API = '/api/v1'

/**
 * Executable answer to "who can rate an event?".
 *
 * <p>Every fixture is arranged so that exactly one rule is broken at a time.
 * Asha holds a confirmed booking for the called-off gig, for instance, so the
 * only thing that can produce a 403 there is the event's CANCELLED status —
 * if the assertion passes for the wrong reason the seed data would have to be
 * wrong too.
 */

async function login(request, who) {
  const res = await request.post(`${API}/auth/login`, {
    data: { email: ids.emails[who], password: ids.password },
  })
  expect(res.status(), `login as ${who}`).toBe(200)
  return { Authorization: `Bearer ${(await res.json()).data.accessToken}` }
}

async function rate(request, headers, eventId, score = 5, extra = {}) {
  return request.post(`${API}/ratings`, {
    headers,
    data: { eventId, score, ...extra },
  })
}

async function message(res) {
  return (await res.json())?.error?.message ?? ''
}

function report(label, status, detail = '') {
  console.log(`    ${String(status).padEnd(4)} ${label}${detail ? ` — ${detail}` : ''}`)
}

function heading(text) {
  console.log(`\n${'─'.repeat(76)}\n${text}\n${'─'.repeat(76)}`)
}

// ---------------------------------------------------------------------------

test.describe.serial('Who can rate an event', () => {
  test('cleanup — start from no ratings', async ({ request }) => {
    for (const who of ['asha', 'bikash', 'chandra', 'deepa']) {
      const headers = await login(request, who)
      const mine = await (await request.get(`${API}/ratings/me?size=100`, { headers })).json()
      for (const r of mine.data.content) {
        expect((await request.delete(`${API}/ratings/${r.id}`, { headers })).status()).toBe(200)
      }
    }
  })

  // =========================================================================
  test('rule 1 — you must be signed in as an ATTENDEE', async ({ request }) => {
    heading('Rule 1 · Role')

    const anonymous = await request.post(`${API}/ratings`, {
      data: { eventId: ids.past.techSummit, score: 5 },
    })
    expect(anonymous.status()).toBe(401)
    report('anonymous', anonymous.status())

    // An organizer runs events; rating their own would be marking their own
    // homework, and the route simply is not open to them.
    const organizer = await rate(request, await login(request, 'organizer'), ids.past.techSummit)
    expect(organizer.status()).toBe(403)
    report('ORGANIZER', organizer.status())

    // Admins moderate ratings but never author them.
    const admin = await rate(request, await login(request, 'admin'), ids.past.techSummit)
    expect(admin.status()).toBe(403)
    report('ADMIN', admin.status())

    const attendee = await rate(request, await login(request, 'asha'), ids.past.techSummit)
    expect(attendee.status()).toBe(201)
    report('ATTENDEE', attendee.status(), 'created')

    // Leave the matrix clean for the rules that follow.
    const headers = await login(request, 'asha')
    const created = (await attendee.json()).data
    expect((await request.delete(`${API}/ratings/${created.id}`, { headers })).status()).toBe(200)
  })

  // =========================================================================
  test('rule 2 — you must have completed an attendee profile', async ({ request }) => {
    heading('Rule 2 · Attendee profile')

    // Right role, but no profile row — so there is nothing to attribute the
    // rating to and nothing the recommender could ever key off.
    const res = await rate(request, await login(request, 'noProfile'), ids.past.techSummit)
    expect(res.status()).toBe(404)
    report('ATTENDEE without a profile', res.status(), await message(res))
  })

  // =========================================================================
  test('rule 3 — the event must exist, be live, and have started', async ({ request }) => {
    heading('Rule 3 · The event')

    const headers = await login(request, 'asha')

    const missing = await rate(request, headers, 999_999)
    expect(missing.status()).toBe(404)
    report('event does not exist', missing.status(), await message(missing))

    // Asha holds a CONFIRMED booking for this one and it started 20 days ago,
    // so its CANCELLED status is the only thing left to reject it.
    const calledOff = await rate(request, headers, ids.blocked.calledOffGig)
    expect(calledOff.status()).toBe(403)
    expect(await message(calledOff)).toContain('CANCELLED')
    report('event was called off', calledOff.status(), await message(calledOff))

    // Likewise: she has a confirmed ticket, it just has not happened yet.
    const future = await rate(request, headers, ids.upcoming.roboticsExpo)
    expect(future.status()).toBe(403)
    expect(await message(future)).toContain('not started yet')
    report('event has not started', future.status(), await message(future))
  })

  // =========================================================================
  test('rule 4 — you must hold a CONFIRMED booking for that event', async ({ request }) => {
    heading('Rule 4 · Proof of attendance')

    // Esha booked nothing at all.
    const never = await rate(request, await login(request, 'esha'), ids.past.techSummit)
    expect(never.status()).toBe(403)
    expect(await message(never)).toContain('confirmed booking')
    report('no booking at all', never.status(), await message(never))

    // Asha booked the heritage walk and then cancelled. A cancelled booking is
    // not attendance, so it does not earn an opinion.
    const headers = await login(request, 'asha')
    const cancelled = await rate(request, headers, ids.blocked.refundedShow)
    expect(cancelled.status()).toBe(403)
    expect(await message(cancelled)).toContain('confirmed booking')
    report('booking was CANCELLED', cancelled.status(), await message(cancelled))

    const confirmed = await rate(request, headers, ids.past.techSummit, 5)
    expect(confirmed.status()).toBe(201)
    report('booking is CONFIRMED', confirmed.status(), 'created')
  })

  // =========================================================================
  test('rule 5 — one rating per attendee per event', async ({ request }) => {
    heading('Rule 5 · One opinion each')

    // The rating from rule 4 is still there.
    const again = await rate(request, await login(request, 'asha'), ids.past.techSummit, 1)
    expect(again.status()).toBe(409)
    report('same attendee, same event', again.status(), await message(again))

    // Someone else rating the same event is of course fine.
    const other = await rate(request, await login(request, 'bikash'), ids.past.techSummit, 4)
    expect(other.status()).toBe(201)
    report('different attendee, same event', other.status(), 'created')
  })

  // =========================================================================
  test('identity — the caller cannot rate on somebody else’s behalf', async ({ request }) => {
    heading('Identity comes from the token, not the payload')

    // EventRatingRequest has no attendeeId field, so this is silently ignored
    // rather than honoured. An attendee id in a body is a claim, not proof.
    const headers = await login(request, 'chandra')
    const res = await rate(request, headers, ids.past.techSummit, 5, {
      attendeeId: ids.attendees.asha,
    })
    expect(res.status()).toBe(201)

    const created = (await res.json()).data
    expect(created.attendeeId).toBe(ids.attendees.chandra)
    expect(created.attendeeId).not.toBe(ids.attendees.asha)
    report('posted attendeeId=' + ids.attendees.asha, res.status(),
      `stored against ${created.attendeeName} (id ${created.attendeeId})`)
  })

  // =========================================================================
  test('score — only 1..5 is accepted', async ({ request }) => {
    heading('Score bounds')

    const headers = await login(request, 'deepa')
    for (const score of [0, 6, -3]) {
      const res = await rate(request, headers, ids.past.techSummit, score)
      expect(res.status()).toBe(400)
      report(`score=${score}`, res.status(), await message(res))
    }
  })

  // =========================================================================
  test('afterwards — who may change or read a rating', async ({ request }) => {
    heading('After the rating exists')

    const ashaHeaders = await login(request, 'asha')
    const mine = await (await request.get(`${API}/ratings/me?size=10`, { headers: ashaHeaders })).json()
    const ashaRating = mine.data.content[0]

    // The owner can revise their own.
    const update = await request.put(`${API}/ratings/${ashaRating.id}`, {
      headers: ashaHeaders,
      data: { score: 4, review: 'Revised after thinking about it.' },
    })
    expect(update.status()).toBe(200)
    expect((await update.json()).data.score).toBe(4)
    report('owner updates own rating', update.status())

    // A different attendee cannot touch it, even though their role allows PUT.
    const intruder = await request.put(`${API}/ratings/${ashaRating.id}`, {
      headers: await login(request, 'bikash'),
      data: { score: 1 },
    })
    expect(intruder.status()).toBe(403)
    report('another attendee edits it', intruder.status(), await message(intruder))

    // Reviews and summaries are public — no Authorization header at all.
    const summary = await request.get(`${API}/ratings/events/${ids.past.techSummit}/summary`)
    expect(summary.status()).toBe(200)
    const body = (await summary.json()).data
    report('anonymous reads the summary', summary.status(),
      `avg ${body.averageScore} from ${body.totalRatings} ratings`)

    const reviews = await request.get(`${API}/ratings/events/${ids.past.techSummit}`)
    expect(reviews.status()).toBe(200)
    report('anonymous reads the reviews', reviews.status(),
      `${(await reviews.json()).data.content.length} shown`)

    // Admins cannot author a rating but can remove one — that is moderation.
    const adminDelete = await request.delete(`${API}/ratings/${ashaRating.id}`, {
      headers: await login(request, 'admin'),
    })
    expect(adminDelete.status()).toBe(200)
    report('admin deletes a rating', adminDelete.status(), 'moderation')
  })

  // =========================================================================
  test('cleanup — leave no ratings behind', async ({ request }) => {
    for (const who of ['asha', 'bikash', 'chandra', 'deepa']) {
      const headers = await login(request, who)
      const mine = await (await request.get(`${API}/ratings/me?size=100`, { headers })).json()
      for (const r of mine.data.content) {
        await request.delete(`${API}/ratings/${r.id}`, { headers })
      }
    }
    console.log('\n  matrix reset — the recommendation demo can run from scratch\n')
  })
})
