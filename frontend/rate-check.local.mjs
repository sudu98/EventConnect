import { chromium } from '@playwright/test'

const APP = 'http://localhost:4200'
const browser = await chromium.launch({ headless: !process.env.HEADED, slowMo: Number(process.env.SLOW_MO ?? 0) })
const page = await browser.newPage({ viewport: { width: 1440, height: 1000 } })

await page.goto(`${APP}/login`)
await page.getByLabel('Email').fill(process.env.EMAIL)
await page.getByLabel('Password').fill(process.env.PASSWORD)
await page.getByRole('button', { name: 'Sign in' }).click()
await page.waitForURL((u) => !u.pathname.includes('/login'), { timeout: 30000 })

await page.goto(`${APP}/my/ratings`)
await page
  .getByText(/Loading/)
  .first()
  .waitFor({ state: 'detached', timeout: 40000 })
  .catch(() => {})
await page.waitForTimeout(2000)
console.log('--- /my/ratings ---')
console.log((await page.locator('main').innerText()).split('\n').filter(Boolean).slice(0, 14).map((l) => '  ' + l).join('\n'))
console.log(`  star controls on page: ${await page.locator('[aria-label*="star" i], button[aria-label*="Rate" i]').count()}`)
await page.screenshot({ path: './drive-shots.local/92-rate-events.png', fullPage: true })

// What the API says if we try to rate anyway.
const result = await page.evaluate(async () => {
  const token = localStorage.getItem('ec.token')
  const r = await fetch('/api/v1/ratings', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json', Authorization: `Bearer ${token}` },
    body: JSON.stringify({ eventId: 1, score: 5, review: 'Great event' }),
  })
  return { status: r.status, body: await r.text() }
})
console.log(`\n--- POST /api/v1/ratings (event 1) -> HTTP ${result.status} ---`)
console.log('  ' + result.body.slice(0, 300))

await browser.close()
