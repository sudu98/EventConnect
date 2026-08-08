import { test, expect, request as playwrightRequest } from '@playwright/test'
import { readFileSync } from 'node:fs'
import { fileURLToPath } from 'node:url'
import { dirname, join } from 'node:path'

const here = dirname(fileURLToPath(import.meta.url))
const ids = JSON.parse(readFileSync(join(here, 'demo-ids.json'), 'utf8'))
const shots = join(here, 'screenshots')

const API_BASE = process.env.DEMO_API_BASE ?? 'http://localhost:8081'
const API = '/api/v1'

/**
 * Asha's taste, entered through the browser rather than posted as JSON —
 * three technology events loved, two music events not.
 */
const ASHA_RATINGS = [
  { key: 'techSummit', title: 'Nepal Tech Summit 2026', stars: 5, review: 'Superb speaker line-up.' },
  { key: 'aiWorkshop', title: 'AI Builders Workshop', stars: 5, review: 'Hands-on and genuinely useful.' },
  { key: 'codeCamp', title: 'Kathmandu Code Camp', stars: 4, review: 'Good pace, great people.' },
  { key: 'acousticNight', title: 'Himalayan Acoustic Night', stars: 2, review: 'Not really my thing.' },
  { key: 'rockFestival', title: 'Pokhara Rock Festival', stars: 1, review: 'Too loud for me.' },
]

/** The neighbours Asha needs to exist before her ratings can find anyone. */
const OTHERS = {
  bikash: { techSummit: 5, aiWorkshop: 4, codeCamp: 5, acousticNight: 2, rockFestival: 2 },
  chandra: { techSummit: 1, aiWorkshop: 2, codeCamp: 1, acousticNight: 5, rockFestival: 5 },
  deepa: { techSummit: 2, aiWorkshop: 1, codeCamp: 2, acousticNight: 5, rockFestival: 4 },
}

async function token(api, who) {
  const res = await api.post(`${API}/auth/login`, {
    data: { email: ids.emails[who], password: ids.password },
    headers: { 'Content-Type': 'application/json' },
  })
  expect(res.status(), `login as ${who}`).toBe(200)
  return (await res.json()).data.accessToken
}

async function signIn(page, who) {
  await page.goto('/login')
  await page.getByLabel('Email').fill(ids.emails[who])
  await page.getByLabel('Password').fill(ids.password)
  await page.getByRole('button', { name: /sign in/i }).click()
  await expect(page.getByRole('link', { name: 'For you' }).first()).toBeVisible()
}

// ---------------------------------------------------------------------------

test.describe.configure({ mode: 'serial' })

test.beforeAll(async () => {
  const api = await playwrightRequest.newContext({ baseURL: API_BASE })

  // The neighbourhood has to exist for Asha's ratings to land her anywhere.
  // 409 just means a previous run already posted these.
  for (const [who, scores] of Object.entries(OTHERS)) {
    const headers = {
      Authorization: `Bearer ${await token(api, who)}`,
      'Content-Type': 'application/json',
    }
    for (const [key, score] of Object.entries(scores)) {
      const res = await api.post(`${API}/ratings`, {
        headers,
        data: { eventId: ids.past[key], score },
      })
      expect([201, 409]).toContain(res.status())
    }
  }

  // Asha starts blank, so the browser run can show the before and the after.
  const ashaHeaders = {
    Authorization: `Bearer ${await token(api, 'asha')}`,
    'Content-Type': 'application/json',
  }
  const mine = await (await api.get(`${API}/ratings/me?size=100`, { headers: ashaHeaders })).json()
  for (const rating of mine.data.content) {
    expect((await api.delete(`${API}/ratings/${rating.id}`, { headers: ashaHeaders })).status()).toBe(200)
  }

  await api.dispose()
})

// ---------------------------------------------------------------------------

test('before rating — "For you" admits it has nothing personal to go on', async ({ page }) => {
  await signIn(page, 'asha')
  await page.getByRole('link', { name: 'For you' }).first().click()
  await expect(page).toHaveURL(/\/my\/for-you$/)

  const cards = page.getByTestId('recommendation-card')
  await expect(cards.first()).toBeVisible()

  // With no ratings there is no neighbourhood, so every card must be a
  // popularity fallback — and the page must say so rather than implying
  // these are personal picks.
  await expect(page.getByTestId('cold-start-notice')).toBeVisible()
  const strategies = await cards.evaluateAll((els) => els.map((e) => e.dataset.strategy))
  expect(strategies.length).toBeGreaterThan(0)
  for (const strategy of strategies) expect(strategy).toMatch(/POPULARITY$/)

  console.log(`\n  Before rating — strategies on screen: ${[...new Set(strategies)].join(', ')}`)
  await page.screenshot({ path: join(shots, '1-for-you-cold-start.png'), fullPage: true })
})

test('rating — Asha rates five events she attended, through the UI', async ({ page }) => {
  await signIn(page, 'asha')
  await page.getByRole('link', { name: 'Rate events' }).first().click()
  await expect(page).toHaveURL(/\/my\/ratings$/)

  // Only events she attended and that have already happened are offered.
  await expect(page.getByTestId(`rate-card-${ids.past.techSummit}`)).toBeVisible()
  await expect(page.getByTestId(`rate-card-${ids.upcoming.devFest}`)).toHaveCount(0)

  await page.screenshot({ path: join(shots, '2-rate-events-empty.png'), fullPage: true })

  for (const { key, title, stars, review } of ASHA_RATINGS) {
    const card = page.getByTestId(`rate-card-${ids.past[key]}`)
    await card.getByRole('radio', { name: `${stars} star${stars === 1 ? '' : 's'}` }).click()
    await card.getByLabel(`Review for ${title}`).fill(review)
    await card.getByTestId(`save-rating-${ids.past[key]}`).click()

    // The card re-renders with a Rated badge once the POST comes back.
    await expect(card.getByText('Rated')).toBeVisible()
    console.log(`  rated "${title}" ${stars}/5`)
  }

  await page.screenshot({ path: join(shots, '3-rate-events-done.png'), fullPage: true })
})

test('after rating — "For you" is personalised and says why', async ({ page }) => {
  await signIn(page, 'asha')
  await page.goto('/my/for-you')

  const cards = page.getByTestId('recommendation-card')
  await expect(cards.first()).toBeVisible()

  // The cold-start banner is gone because real neighbours were found.
  await expect(page.getByTestId('cold-start-notice')).toHaveCount(0)

  const rows = await cards.evaluateAll((els) =>
    els.map((e) => ({
      category: e.dataset.category,
      strategy: e.dataset.strategy,
      predicted: Number(e.dataset.predicted),
    })),
  )

  console.log('\n  After rating:')
  for (const row of rows) {
    console.log(`    ${String(row.predicted).padStart(5)}/5  ${row.strategy.padEnd(20)} ${row.category}`)
  }

  // Asha rated technology up and music down; the top pick must follow.
  expect(rows[0].category).toContain('Technology')
  expect(rows[0].strategy).toBe('CATEGORY_AFFINITY')

  // And a music event must score below it, not merely appear later.
  const music = rows.find((r) => r.category.includes('Music'))
  expect(music.predicted).toBeLessThan(rows[0].predicted)

  // Robotics & AI Expo is technology, but she already holds a ticket for it.
  const shown = await cards.evaluateAll((els) => els.map((e) => Number(e.dataset.eventId)))
  expect(shown).not.toContain(ids.upcoming.roboticsExpo)

  // The card explains itself rather than presenting a bare number.
  await expect(cards.first()).toContainText('Attendees with taste like yours')

  await page.screenshot({ path: join(shots, '4-for-you-personalised.png'), fullPage: true })
})

test('a second attendee with the opposite taste sees the opposite ranking', async ({ page }) => {
  await signIn(page, 'chandra')
  await page.goto('/my/for-you')

  const cards = page.getByTestId('recommendation-card')
  await expect(cards.first()).toBeVisible()

  const rows = await cards.evaluateAll((els) =>
    els.map((e) => ({ category: e.dataset.category, predicted: Number(e.dataset.predicted) })),
  )

  console.log('\n  Chandra (rated music up, technology down):')
  for (const row of rows) {
    console.log(`    ${String(row.predicted).padStart(5)}/5  ${row.category}`)
  }

  // Same catalogue, same code, opposite person, opposite answer.
  expect(rows[0].category).toContain('Music')
  const tech = rows.find((r) => r.category.includes('Technology'))
  expect(tech.predicted).toBeLessThan(rows[0].predicted)

  await page.screenshot({ path: join(shots, '5-for-you-opposite-taste.png'), fullPage: true })
})
