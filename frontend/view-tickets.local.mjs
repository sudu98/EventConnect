// Clicks "View tickets" on the confirmed booking and reports what lands.
import { chromium } from '@playwright/test'

const APP = 'http://localhost:4200'
const browser = await chromium.launch({ headless: !process.env.HEADED, slowMo: Number(process.env.SLOW_MO ?? 0) })
const page = await browser.newPage({ viewport: { width: 1440, height: 1000 } })

page.on('response', (r) => {
  const u = new URL(r.url())
  if (u.pathname.includes('/tickets')) console.log(`   ${r.request().method()} ${r.status()} ${u.pathname}`)
})
const shot = async (n) => {
  await page.screenshot({ path: `./drive-shots.local/${n}.png`, fullPage: true })
  console.log(`   [shot] ${n}`)
}

await page.goto(`${APP}/login`)
await page.getByLabel('Email').fill(process.env.EMAIL)
await page.getByLabel('Password').fill(process.env.PASSWORD)
await page.getByRole('button', { name: 'Sign in' }).click()
await page.waitForURL((u) => !u.pathname.includes('/login'), { timeout: 30000 })

console.log('=== My bookings ===')
await page.goto(`${APP}/my/bookings`)
await page.getByText(/Loading/).first().waitFor({ state: 'detached', timeout: 45000 }).catch(() => {})
await page.waitForTimeout(2500)

const viewTickets = page.getByRole('link', { name: /View tickets/i })
console.log(`   "View tickets" buttons: ${await viewTickets.count()}`)
console.log((await page.locator('main').innerText()).split('\n').filter(Boolean).slice(0, 18).map((l) => '   ' + l).join('\n'))
await shot('96-bookings-confirmed')

if (!(await viewTickets.count())) {
  console.log('   no confirmed booking with a View tickets action')
  await browser.close()
  process.exit(1)
}

console.log('\n=== clicking "View tickets" ===')
await viewTickets.first().click()
await page.waitForURL('**/my/tickets', { timeout: 30000 })
await page.getByText(/Loading/).first().waitFor({ state: 'detached', timeout: 45000 }).catch(() => {})
await page.waitForTimeout(3000)
console.log(`   landed on ${new URL(page.url()).pathname}`)
console.log((await page.locator('main').innerText()).split('\n').filter(Boolean).slice(0, 16).map((l) => '   ' + l).join('\n'))
console.log(`   QR canvases/images on page: ${await page.locator('canvas, img[alt*="QR" i]').count()}`)
await shot('97-my-tickets')

// Straight from the API, so the UI's empty state is corroborated.
const raw = await page.evaluate(async () => {
  const t = localStorage.getItem('ec.token')
  const s = JSON.parse(localStorage.getItem('ec.session'))
  const p = await fetch('/api/v1/attendee-profiles?page=0&size=100', { headers: { Authorization: `Bearer ${t}` } })
  const profiles = await p.json()
  const me = profiles.data.content.find((x) => x.userId === s.userId)
  const r = await fetch(`/api/v1/tickets/attendee/${me.attendeeProfileId}?page=0&size=20`, {
    headers: { Authorization: `Bearer ${t}` },
  })
  return { attendeeId: me.attendeeProfileId, status: r.status, body: (await r.text()).slice(0, 300) }
})
console.log(`\nGET /api/v1/tickets/attendee/${raw.attendeeId} -> HTTP ${raw.status}`)
console.log('   ' + raw.body)

await browser.close()
