// The complete chain, end to end, in one browser session:
// book -> checkout -> pay with Khalti -> return -> verify -> CONFIRMED -> ticket + QR.
import { chromium } from '@playwright/test'
import { mkdirSync } from 'node:fs'

const APP = 'http://localhost:4200'
const SHOTS = './drive-shots.local'
mkdirSync(SHOTS, { recursive: true })

const browser = await chromium.launch({
  headless: !process.env.HEADED,
  slowMo: Number(process.env.SLOW_MO ?? 0),
})
const page = await browser.newPage({ viewport: { width: 1440, height: 1100 } })

const api = []
page.on('response', (r) => {
  const u = new URL(r.url())
  if (u.pathname.startsWith('/api')) api.push(`${r.request().method()} ${r.status()} ${u.pathname}`)
})
const shot = async (n) => {
  await page.screenshot({ path: `${SHOTS}/${n}.png`, fullPage: true })
  console.log(`   [shot] ${n}`)
}
const step = (n) => console.log(`\n=== ${n} ===`)

step('Sign in')
await page.goto(`${APP}/login`)
await page.getByLabel('Email').fill(process.env.EMAIL)
await page.getByLabel('Password').fill(process.env.PASSWORD)
await page.getByRole('button', { name: 'Sign in' }).click()
await page.waitForURL((u) => !u.pathname.includes('/login'), { timeout: 30000 })

step('1. Book a ticket')
await page.goto(`${APP}/events/${process.env.EVENT_ID}`)
await page.getByRole('button', { name: 'Book now' }).waitFor({ timeout: 30000 })
await page.getByRole('button', { name: 'Book now' }).click()
await page.waitForURL(/\/checkout\/\d+/, { timeout: 45000 })
const bookingId = page.url().match(/\/checkout\/(\d+)/)[1]
console.log(`   booking ${bookingId}`)
await page.waitForTimeout(2500)
await shot('B1-checkout')

step('2. Pay with Khalti')
await page.getByRole('button', { name: /Pay .* with Khalti/i }).click()

// The gateway sends the browser back to /payment/result?pidx=... on its own.
await page.waitForURL(/\/payment\/result/, { timeout: 45000 })
const pidx = new URL(page.url()).searchParams.get('pidx')
console.log(`   returned to ${new URL(page.url()).pathname} with pidx=${pidx}`)

step('3. Backend verifies with the gateway')
await page
  .getByText(/Confirming your payment/)
  .waitFor({ state: 'detached', timeout: 45000 })
  .catch(() => console.log('   (still confirming after 45s)'))
await page.waitForTimeout(2000)
await shot('B2-payment-result')
console.log(
  (await page.locator('main, body').first().innerText())
    .split('\n')
    .filter(Boolean)
    .slice(7, 20)
    .map((l) => '     ' + l)
    .join('\n'),
)

step('4. Booking is now CONFIRMED')
await page.goto(`${APP}/my/bookings`)
await page.getByText(/Loading/).first().waitFor({ state: 'detached', timeout: 40000 }).catch(() => {})
await page.waitForTimeout(2500)
const bookingsText = await page.locator('main').innerText()
console.log(
  bookingsText.split('\n').filter(Boolean).slice(0, 12).map((l) => '     ' + l).join('\n'),
)
await shot('B3-bookings-confirmed')

step('5. Ticket + QR issued by the payment itself')
await page.goto(`${APP}/my/tickets`)
await page.getByText(/Loading/).first().waitFor({ state: 'detached', timeout: 40000 }).catch(() => {})
await page
  .waitForFunction(() => {
    const els = [...document.querySelectorAll('canvas, img')]
    return els.length > 0
  }, { timeout: 30000 })
  .catch(() => {})
await page.waitForTimeout(2000)
console.log(
  (await page.locator('main').innerText()).split('\n').filter(Boolean).slice(0, 12).map((l) => '     ' + l).join('\n'),
)
console.log(`   QR elements rendered: ${await page.locator('canvas, img[alt*="QR" i]').count()}`)
await shot('B4-ticket-qr')

await browser.close()
console.log(`\n=== payment-related API calls ===`)
console.log(api.filter((l) => /payments|bookings|tickets/.test(l)).join('\n'))
console.log(`\nBOOKING_ID=${bookingId}  PIDX=${pidx}`)
