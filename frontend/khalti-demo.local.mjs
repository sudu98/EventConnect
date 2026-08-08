// Drives the Khalti path as far as it can go without a sandbox secret key:
// book -> checkout with both gateways -> click Khalti -> read the real error,
// then exercise the /payment/result?pidx= verify branch.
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
  if (u.pathname.includes('/payments')) api.push(`${r.request().method()} ${r.status()} ${u.pathname}`)
})
const shot = async (n) => {
  await page.screenshot({ path: `${SHOTS}/${n}.png`, fullPage: true })
  console.log(`   [shot] ${n}`)
}

await page.goto(`${APP}/login`)
await page.getByLabel('Email').fill(process.env.EMAIL)
await page.getByLabel('Password').fill(process.env.PASSWORD)
await page.getByRole('button', { name: 'Sign in' }).click()
await page.waitForURL((u) => !u.pathname.includes('/login'), { timeout: 30000 })

console.log('=== 1. Book a fresh event to reach checkout ===')
await page.goto(`${APP}/events/${process.env.EVENT_ID}`)
await page.getByRole('button', { name: 'Book now' }).waitFor({ timeout: 30000 })
await page.getByRole('button', { name: 'Book now' }).click()
await page.waitForURL(/\/checkout\/\d+/, { timeout: 45000 })
const bookingId = page.url().match(/\/checkout\/(\d+)/)[1]
console.log(`   booking ${bookingId} -> ${page.url()}`)

console.log('\n=== 2. Checkout now offers BOTH gateways ===')
await page.waitForTimeout(3000)
const buttons = await page.getByRole('button').allInnerTexts()
console.log('   payment buttons: ' + buttons.filter((t) => /Pay /.test(t)).map((t) => `"${t.trim()}"`).join(' , '))
await shot('A1-checkout-both-gateways')

console.log('\n=== 3. Click "Pay with Khalti" ===')
const khaltiBtn = page.getByRole('button', { name: /Pay .* with Khalti/i })
console.log(`   found Khalti button: ${(await khaltiBtn.count()) > 0}`)
await khaltiBtn.first().click()
await page.waitForTimeout(6000)
await shot('A2-khalti-clicked')

// The toast carries whatever the backend actually said.
const body = await page.locator('body').innerText()
const msg = (body.match(/Khalti[^\n]*/g) ?? []).join(' | ')
console.log(`   message shown to user: ${msg.slice(0, 260) || '(none found)'}`)
console.log(`   still on checkout (no redirect, as expected): ${page.url().includes('/checkout/')}`)

console.log('\n=== 4. The return-URL branch: /payment/result?pidx=... ===')
await page.goto(`${APP}/payment/result?pidx=demo-pidx-not-a-real-payment&status=Completed`)
// Wait for the verify to settle rather than sampling mid-flight.
await page
  .getByText(/Confirming your payment/)
  .waitFor({ state: 'detached', timeout: 30000 })
  .catch(() => console.log('   (still confirming after 30s)'))
await page.waitForTimeout(1500)
await shot('A3-payment-result-pidx')
console.log('   page says:')
console.log(
  (await page.locator('main, body').first().innerText())
    .split('\n')
    .filter(Boolean)
    .slice(0, 10)
    .map((l) => '     ' + l)
    .join('\n'),
)

await browser.close()
console.log(`\n=== /payments calls ===\n${api.join('\n')}`)
