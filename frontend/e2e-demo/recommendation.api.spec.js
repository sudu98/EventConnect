import { test, expect } from '@playwright/test'
import { readFileSync } from 'node:fs'
import { fileURLToPath } from 'node:url'
import { dirname, join } from 'node:path'

const here = dirname(fileURLToPath(import.meta.url))
const ids = JSON.parse(readFileSync(join(here, 'demo-ids.json'), 'utf8'))

const API = '/api/v1'

/**
 * The rating matrix this demonstration builds, posted one HTTP call at a time
 * through the real endpoint.
 *
 * <p>Asha and Bikash are near-twins: both love the three technology events and
 * are cool on the two music ones. Chandra and Deepa are their mirror image.
 * Esha rates nothing and attended nothing — she is the cold-start and
 * eligibility-gate case.
 *
 * <p>Because they disagree in a *structured* way rather than randomly, the
 * neighbourhoods the engine finds are checkable by hand.
 */
const MATRIX = {
  asha: { techSummit: 5, aiWorkshop: 5, codeCamp: 4, acousticNight: 2, rockFestival: 1 },
  bikash: { techSummit: 5, aiWorkshop: 4, codeCamp: 5, acousticNight: 2, rockFestival: 2 },
  chandra: { techSummit: 1, aiWorkshop: 2, codeCamp: 1, acousticNight: 5, rockFestival: 5 },
  deepa: { techSummit: 2, aiWorkshop: 1, codeCamp: 2, acousticNight: 5, rockFestival: 4 },
}

const TITLES = {
  techSummit: 'Nepal Tech Summit 2026',
  aiWorkshop: 'AI Builders Workshop',
  codeCamp: 'Kathmandu Code Camp',
  acousticNight: 'Himalayan Acoustic Night',
  rockFestival: 'Pokhara Rock Festival',
}

// ---------------------------------------------------------------------------

async function login(request, who) {
  const res = await request.post(`${API}/auth/login`, {
    data: { email: ids.emails[who], password: ids.password },
  })
  expect(res.status(), `login as ${who}`).toBe(200)
  const body = await res.json()
  return { Authorization: `Bearer ${body.data.accessToken}` }
}

async function payload(res) {
  const body = await res.json()
  return body.data
}

function heading(text) {
  console.log(`\n${'─'.repeat(78)}\n${text}\n${'─'.repeat(78)}`)
}

function printRecommendations(who, rows) {
  console.log(`\n  ${who}`)
  if (rows.length === 0) {
    console.log('    (nothing to recommend)')
    return
  }
  rows.forEach((r, i) => {
    console.log(
      `    ${i + 1}. ${r.event.title.padEnd(26)} ` +
        `${String(r.predictedRating).padStart(5)}/5  ` +
        `conf ${String(r.confidence).padStart(4)}  ` +
        `${r.strategy.padEnd(20)} ${r.event.categoryName}`,
    )
    console.log(`       └─ ${r.reason}`)
  })
}

// ---------------------------------------------------------------------------

test.describe.serial('Collaborative filtering: rate events, then get recommendations', () => {
  test('reset — clear ratings left by any previous run', async ({ request }) => {
    let removed = 0
    for (const who of Object.keys(MATRIX)) {
      const headers = await login(request, who)
      const mine = await payload(await request.get(`${API}/ratings/me?size=100`, { headers }))
      for (const rating of mine.content) {
        const res = await request.delete(`${API}/ratings/${rating.id}`, { headers })
        expect(res.status()).toBe(200)
        removed++
      }
    }
    console.log(`\n  cleared ${removed} rating(s) — starting from an empty matrix`)
  })

  test('eligibility — an attendee who never attended cannot rate', async ({ request }) => {
    heading('1 · The rating gate')

    const headers = await login(request, 'esha')
    const res = await request.post(`${API}/ratings`, {
      headers,
      data: { eventId: ids.past.techSummit, score: 5, review: 'I was not there, but 5 stars!' },
    })

    // Esha holds no confirmed booking for this event. Letting her rate would
    // put an unearned opinion into every similarity computed from it.
    expect(res.status()).toBe(403)
    const body = await res.json()
    console.log(`\n  Esha rates an event she never attended → HTTP ${res.status()}`)
    console.log(`    "${body.error.message}"`)
    expect(body.error.message).toContain('confirmed booking')
  })

  test('eligibility — an event that has not happened yet cannot be rated', async ({ request }) => {
    const headers = await login(request, 'asha')
    const res = await request.post(`${API}/ratings`, {
      headers,
      // Asha genuinely holds a confirmed booking for this one — but it is in
      // the future, so there is nothing to have an opinion about yet.
      data: { eventId: ids.upcoming.roboticsExpo, score: 5 },
    })

    expect(res.status()).toBe(403)
    const body = await res.json()
    console.log(`\n  Asha rates an event that has not started → HTTP ${res.status()}`)
    console.log(`    "${body.error.message}"`)
    expect(body.error.message).toContain('not started yet')
  })

  test('ratings — four attendees rate five past events', async ({ request }) => {
    heading('2 · Building the rating matrix through the real API')

    console.log(`\n  ${'attendee'.padEnd(9)}${Object.keys(TITLES).map((k) => k.slice(0, 9).padStart(11)).join('')}`)
    for (const [who, scores] of Object.entries(MATRIX)) {
      const headers = await login(request, who)
      const row = []
      for (const [key, score] of Object.entries(scores)) {
        const res = await request.post(`${API}/ratings`, {
          headers,
          data: { eventId: ids.past[key], score, review: `${score}/5 from ${who}` },
        })
        expect(res.status(), `${who} rating ${key}`).toBe(201)
        row.push(String(score).padStart(11))
      }
      console.log(`  ${who.padEnd(9)}${row.join('')}`)
    }
    console.log('\n  20 ratings posted — 4 attendees × 5 events')
  })

  test('ratings — the same attendee cannot rate an event twice', async ({ request }) => {
    const headers = await login(request, 'asha')
    const res = await request.post(`${API}/ratings`, {
      headers,
      data: { eventId: ids.past.techSummit, score: 1 },
    })

    // One opinion per attendee per event keeps the matrix well formed.
    expect(res.status()).toBe(409)
    console.log(`\n  Asha rates the same event again → HTTP ${res.status()}`)
    console.log(`    "${(await res.json()).error.message}"`)
  })

  test('summary — aggregate scores reflect what was posted', async ({ request }) => {
    heading('3 · What the crowd said')

    for (const [key, title] of Object.entries(TITLES)) {
      const summary = await payload(await request.get(`${API}/ratings/events/${ids.past[key]}/summary`))
      const bars = [1, 2, 3, 4, 5].map((s) => `${s}★:${summary.distribution[s]}`).join('  ')
      console.log(`  ${title.padEnd(26)} avg ${String(summary.averageScore).padStart(4)}  (${summary.totalRatings} ratings)   ${bars}`)
    }

    const techSummit = await payload(
      await request.get(`${API}/ratings/events/${ids.past.techSummit}/summary`),
    )
    // 5 + 5 + 1 + 2 over four attendees.
    expect(techSummit.totalRatings).toBe(4)
    expect(techSummit.averageScore).toBeCloseTo(3.25, 2)
  })

  test('recommendations — opposite tastes produce opposite rankings', async ({ request }) => {
    heading('4 · Personalised recommendations (GET /recommendations/me)')

    const profile = {
      asha: 'rated technology 5/5/4, music 2/1',
      bikash: 'rated technology 5/4/5, music 2/2',
      chandra: 'rated technology 1/2/1, music 5/5',
      deepa: 'rated technology 2/1/2, music 5/4',
    }

    const results = {}
    for (const who of ['asha', 'bikash', 'chandra', 'deepa']) {
      const headers = await login(request, who)
      results[who] = await payload(await request.get(`${API}/recommendations/me`, { headers }))
      printRecommendations(`${who} — ${profile[who]}`, results[who])
    }

    // Asha and Bikash rated technology up and music down; the engine found each
    // other as neighbours and pushed a technology event to the top.
    expect(results.asha[0].event.categoryName).toContain('Technology')
    expect(results.bikash[0].event.categoryName).toContain('Technology')

    // Chandra and Deepa are the mirror image, and get the mirror ranking from
    // exactly the same code path and the same catalogue.
    expect(results.chandra[0].event.categoryName).toContain('Music')
    expect(results.deepa[0].event.categoryName).toContain('Music')

    // The whole point: same events, same algorithm, different people.
    expect(results.asha[0].event.id).not.toBe(results.chandra[0].event.id)

    // A music event must rank below a technology one for Asha, and vice versa.
    const ashaMusic = results.asha.find((r) => r.event.categoryName.includes('Music'))
    expect(ashaMusic.predictedRating).toBeLessThan(results.asha[0].predictedRating)
  })

  test('recommendations — an event you already booked is not suggested', async ({ request }) => {
    heading('5 · Candidate filtering')

    const headers = await login(request, 'asha')
    const rows = await payload(await request.get(`${API}/recommendations/me`, { headers }))
    const suggested = rows.map((r) => r.event.id)

    // Robotics & AI Expo is technology — Asha's strongest category — so it
    // would otherwise rank at or near the top. She already holds a confirmed
    // booking for it, so it is dropped from the candidate pool entirely.
    expect(suggested).not.toContain(ids.upcoming.roboticsExpo)
    console.log(
      `\n  Robotics & AI Expo (technology, id ${ids.upcoming.roboticsExpo}) is absent from Asha's list`,
    )
    console.log(`    because she already holds a confirmed booking for it.`)
    console.log(`    suggested ids: [${suggested.join(', ')}]`)

    // Nor is anything she has already rated.
    for (const pastId of Object.values(ids.past)) {
      expect(suggested).not.toContain(pastId)
    }
    console.log(`    none of the five events she rated are suggested back to her either.`)
  })

  test('recommendations — a brand new attendee falls back to popularity', async ({ request }) => {
    heading('6 · Cold start')

    const headers = await login(request, 'esha')
    const rows = await payload(await request.get(`${API}/recommendations/me`, { headers }))
    printRecommendations('esha — has never rated anything', rows)

    // With no ratings there is no neighbourhood, so nothing can be
    // personalised. The engine says so rather than inventing a preference.
    expect(rows.length).toBeGreaterThan(0)
    for (const row of rows) {
      expect(['CATEGORY_POPULARITY', 'GLOBAL_POPULARITY']).toContain(row.strategy)
      expect(row.confidence).toBeLessThan(0.3)
    }
    console.log('\n  Every entry is a popularity fallback with low confidence — no false personalisation.')
  })

  test('similar events — item-based CF over the events that do have ratings', async ({ request }) => {
    heading('7 · "Attendees who liked this also liked" (item-based CF)')

    const rows = await payload(
      await request.get(`${API}/recommendations/events/${ids.past.techSummit}/similar`),
    )

    console.log(`\n  Similar to "${TITLES.techSummit}":`)
    rows.forEach((r, i) =>
      console.log(
        `    ${i + 1}. ${r.event.title.padEnd(26)} similarity ${String(r.similarity).padStart(5)}  ${r.event.categoryName}`,
      ),
    )

    const similarIds = rows.map((r) => r.event.id)
    // The other two technology events were rated the same way by the same
    // people, so adjusted cosine puts them alongside it.
    expect(similarIds).toContain(ids.past.aiWorkshop)
    expect(similarIds).toContain(ids.past.codeCamp)
    // The music events were rated in opposition — negative similarity, dropped.
    expect(similarIds).not.toContain(ids.past.acousticNight)
    expect(similarIds).not.toContain(ids.past.rockFestival)
    console.log('\n  Both music events correlate negatively and are dropped, not merely ranked last.')
  })

  test('strategy census — which code paths the recommendation flow actually used', async ({ request }) => {
    heading('8 · Which strategies fired')

    const census = {}
    for (const who of ['asha', 'bikash', 'chandra', 'deepa', 'esha']) {
      const headers = await login(request, who)
      const rows = await payload(await request.get(`${API}/recommendations/me`, { headers }))
      for (const row of rows) census[row.strategy] = (census[row.strategy] ?? 0) + 1
    }

    console.log('')
    for (const [strategy, count] of Object.entries(census).sort((a, b) => b[1] - a[1])) {
      console.log(`    ${strategy.padEnd(22)} ${count}`)
    }
    expect(Object.keys(census).length).toBeGreaterThan(0)
  })
})
