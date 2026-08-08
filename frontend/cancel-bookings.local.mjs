// Cancels every outstanding booking through the UI.
import { chromium } from '@playwright/test'

const BASE = 'http://localhost:4200'
const browser = await chromium.launch({
  headless: !process.env.HEADED,
  slowMo: Number(process.env.SLOW_MO ?? 0),
})
const page = await browser.newPage({ viewport: { width: 1440, height: 1000 } })
page.on('response', (r) => {
  const u = new URL(r.url())
  if (u.pathname.includes('/bookings') && r.request().method() !== 'GET')
    console.log(`   ${r.request().method()} ${r.status()} ${u.pathname}`)
})

await page.goto(`${BASE}/login`)
await page.getByLabel('Email').fill(process.env.EMAIL)
await page.getByLabel('Password').fill(process.env.PASSWORD)
await page.getByRole('button', { name: 'Sign in' }).click()
await page.waitForURL((u) => !u.pathname.includes('/login'), { timeout: 30000 })

for (let round = 1; round <= 6; round++) {
  await page.goto(`${BASE}/my/bookings`)
  const cancel = page.getByRole('button', { name: 'Cancel', exact: true })
  await cancel.first().waitFor({ timeout: 20000 }).catch(() => {})
  const n = await cancel.count()
  if (!n) {
    console.log(`round ${round}: nothing left to cancel`)
    break
  }
  console.log(`round ${round}: ${n} cancellable booking(s)`)
  await cancel.first().click()
  const confirm = page.getByRole('dialog').getByRole('button', { name: 'Yes, cancel it' })
  await confirm.waitFor({ timeout: 15000 })
  await confirm.click()
  await page.waitForTimeout(4000)
}

await page.goto(`${BASE}/my/bookings`)
await page.waitForTimeout(4000)
await page.screenshot({ path: './drive-shots.local/64-bookings-final.png', fullPage: true })
console.log('\n--- final bookings page ---')
console.log((await page.locator('main').innerText()).split('\n').filter(Boolean).slice(0, 25).join('\n'))
await browser.close()
