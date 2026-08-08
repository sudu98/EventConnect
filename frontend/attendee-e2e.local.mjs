// Full attendee journey through the real UI against the live backend:
// browse anonymously -> sign in -> book -> checkout -> tickets -> cancel.
import { chromium } from '@playwright/test'
import { mkdirSync } from 'node:fs'

const BASE = 'http://localhost:4200'
const SHOTS = './drive-shots.local'
mkdirSync(SHOTS, { recursive: true })

const EMAIL = process.env.EMAIL
const PASSWORD = process.env.PASSWORD

const browser = await chromium.launch({
  headless: !process.env.HEADED,
  slowMo: Number(process.env.SLOW_MO ?? 0),
})
const page = await browser.newPage({ viewport: { width: 1440, height: 1000 } })

const api = []
const failures = []
page.on('response', (r) => {
  const u = new URL(r.url())
  if (!u.pathname.startsWith('/api')) return
  const line = `${r.request().method()} ${r.status()} ${u.pathname}`
  api.push(line)
  if (r.status() >= 400) failures.push(line)
})
page.on('console', (m) => {
  if (m.type() === 'error' && !m.text().includes('status of 4')) failures.push(`console: ${m.text()}`)
})

const shot = async (n) => {
  await page.screenshot({ path: `${SHOTS}/${n}.png`, fullPage: true })
  console.log(`   [shot] ${n}`)
}
const step = (n) => console.log(`\n=== ${n} ===`)
const text = async (sel) => (await page.locator(sel).first().innerText().catch(() => '')).trim()

// Cards mount as skeletons first; counting before they resolve reads 0 and
// looks like an empty catalogue.
const cardCount = async () => {
  await page
    .locator('a[href^="/events/"]')
    .first()
    .waitFor({ timeout: 30000 })
    .catch(() => {})
  return page.locator('a[href^="/events/"]').count()
}
const show = async (label, sel = 'main', lines = 20) =>
  console.log(
    `   ${label}\n` +
      (await text(sel))
        .split('\n')
        .filter(Boolean)
        .slice(0, lines)
        .map((l) => '     ' + l)
        .join('\n'),
  )

/* ------------------------------------------------- 1. anonymous browsing */
step('1. Public browsing (signed out)')
await page.goto(BASE)
console.log(`   home shows ${await cardCount()} event links`)
await shot('50-home-anon')

step('2. Browse + search + filter')
await page.goto(`${BASE}/events`)
console.log(`   all events: ${await cardCount()} cards`)

await page.getByLabel('Search events').fill('Kathmandu')
await page.waitForTimeout(3000)
console.log(`   search "Kathmandu": ${await cardCount()} cards`)
await shot('51-events-search')

await page.getByLabel('Search events').fill('Himalayan')
await page.waitForTimeout(3000)
console.log(`   search "Himalayan": ${await cardCount()} cards`)

await page.getByLabel('Search events').fill('')
await page.waitForTimeout(2000)
await page.getByLabel('Sort events').selectOption('price-desc')
await page.waitForTimeout(3000)
const prices = await page.locator('a[href^="/events/"]').allInnerTexts()
console.log(`   sorted price-desc: ${prices.length} cards`)
console.log(`   price order: ${prices.map((t) => (t.match(/Rs\.\s*[\d,]+/) ?? ['?'])[0]).join(' -> ')}`)
await shot('52-events-sorted')

/* --------------------------------------------------------- 3. event detail */
step('3. Event detail')
const firstEvent = await page.locator('a[href^="/events/"]').first().getAttribute('href')
await page.goto(BASE + firstEvent)
await page.waitForTimeout(2500)
const title = await text('h1')
console.log(`   viewing: "${title}" (${firstEvent})`)
console.log(`   CTA when signed out: "${await text('button:has-text("Sign in to book"), button:has-text("Book now")')}"`)
await shot('53-event-detail-anon')

/* -------------------------------------------------------------- 4. sign in */
step('4. Sign in as attendee')
await page.goto(`${BASE}/login`)
await page.getByLabel('Email').fill(EMAIL)
await page.getByLabel('Password').fill(PASSWORD)
await page.getByRole('button', { name: 'Sign in' }).click()
await page.waitForURL((u) => !u.pathname.includes('/login'), { timeout: 30000 })
console.log(`   signed in -> ${page.url()}`)
await shot('54-signed-in')

/* ----------------------------------------------------------- 5. book seats */
step('5. Book tickets')
await page.goto(BASE + firstEvent)
await page.waitForTimeout(2500)
await page.getByLabel('Increase quantity').click() // 1 -> 2
await page.waitForTimeout(800)
await show('booking panel (quantity 2):', 'main', 30)
await shot('55-event-detail-booking-panel')

await page.getByRole('button', { name: 'Book now' }).click()
const booked = await page
  .waitForURL(/\/checkout\/\d+/, { timeout: 45000 })
  .then(() => true)
  .catch(() => false)
console.log(`   booking created: ${booked}${booked ? ` -> ${page.url()}` : ''}`)

/* ----------------------------------------------------------- 6. checkout */
let bookingId = null
if (booked) {
  bookingId = page.url().match(/\/checkout\/(\d+)/)[1]
  step('6. Checkout')
  await page.waitForTimeout(3000)
  console.log(`   booking #${bookingId} summary:`)
  console.log((await text('main')).split('\n').filter(Boolean).slice(0, 20).map((l) => '     ' + l).join('\n'))
  await shot('56-checkout')

  step('7. Initiate eSewa payment (stops at the gateway hand-off)')
  // Do not follow the redirect — that would leave the app for the real gateway.
  await page.route('**rc-checkout.esewa.com.np/**', (r) => r.abort())
  await page.route('**rc-links.esewa.com.np/**', (r) => r.abort())
  const payBtn = page.getByRole('button', { name: /Pay with eSewa|Pay /i })
  if (await payBtn.count()) {
    const [resp] = await Promise.all([
      page.waitForResponse((r) => r.url().includes('/payments/esewa/initiate'), { timeout: 45000 }).catch(() => null),
      payBtn.first().click(),
    ])
    if (resp) {
      const body = await resp.json().catch(() => null)
      console.log(`   initiate -> HTTP ${resp.status()}`)
      if (body?.data) console.log(`   deeplink: ${body.data.deeplink ?? '(none)'}\n   paymentStatus: ${body.data.paymentStatus}`)
      else console.log(`   body: ${JSON.stringify(body).slice(0, 300)}`)
    } else console.log('   no initiate response captured')
    await page.waitForTimeout(2500)
    await shot('57-after-pay-click')
  } else console.log('   no pay button on the page')
}

/* -------------------------------------------- 8. bookings / tickets / etc */
step('8. My bookings')
await page.goto(`${BASE}/my/bookings`)
await page.waitForTimeout(3500)
console.log((await text('main')).split('\n').filter(Boolean).slice(0, 15).map((l) => '   ' + l).join('\n'))
await shot('58-my-bookings')

step('9. My tickets')
await page.goto(`${BASE}/my/tickets`)
await page.waitForTimeout(3000)
console.log((await text('main')).split('\n').filter(Boolean).slice(0, 10).map((l) => '   ' + l).join('\n'))
await shot('59-my-tickets')

step('10. Notifications')
await page.goto(`${BASE}/my/notifications`)
await page.waitForTimeout(3000)
console.log((await text('main')).split('\n').filter(Boolean).slice(0, 10).map((l) => '   ' + l).join('\n'))
await shot('60-notifications')

step('11. Profile')
await page.goto(`${BASE}/my/profile`)
await page.waitForTimeout(3000)
console.log((await text('main')).split('\n').filter(Boolean).slice(0, 12).map((l) => '   ' + l).join('\n'))
await shot('61-profile')

/* ------------------------------------------------------ 12. cancel booking */
step('12. Cancel the booking')
await page.goto(`${BASE}/my/bookings`)
await page.waitForTimeout(3500)
const cancelBtn = page.getByRole('button', { name: 'Cancel', exact: true })
await cancelBtn.first().waitFor({ timeout: 30000 }).catch(() => {})
if (await cancelBtn.count()) {
  await cancelBtn.first().click()
  await page.waitForTimeout(1200)
  await shot('62-cancel-confirm')
  // Scope to the dialog — the filter tabs behind the overlay also match "Confirm".
  const confirm = page.getByRole('dialog').getByRole('button', { name: 'Yes, cancel it' })
  if (await confirm.count()) {
    await confirm.first().click()
    await page.waitForTimeout(4000)
  }
  await shot('63-after-cancel')
  console.log((await text('main')).split('\n').filter(Boolean).slice(0, 15).map((l) => '   ' + l).join('\n'))
} else console.log('   no cancellable booking found')

await browser.close()
console.log(`\n=== ${api.length} /api calls ===`)
console.log([...new Set(api)].join('\n'))
console.log(`\n=== failures (${failures.length}) ===\n${failures.length ? [...new Set(failures)].join('\n') : '(none)'}`)
console.log(`\nBOOKING_ID=${bookingId}`)
