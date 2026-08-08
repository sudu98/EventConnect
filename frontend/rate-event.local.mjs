// Rates an attended event through the real UI as a signed-in attendee.
import { chromium } from '@playwright/test'

const APP = 'http://localhost:4200'
const browser = await chromium.launch({ headless: !process.env.HEADED, slowMo: Number(process.env.SLOW_MO ?? 0) })
const page = await browser.newPage({ viewport: { width: 1440, height: 1000 } })

const api = []
page.on('response', (r) => {
  const u = new URL(r.url())
  if (u.pathname.includes('/ratings')) api.push(`${r.request().method()} ${r.status()} ${u.pathname}`)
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

console.log('=== /my/ratings ===')
await page.goto(`${APP}/my/ratings`)
await page.getByText(/Loading/).first().waitFor({ state: 'detached', timeout: 45000 }).catch(() => {})
await page.waitForTimeout(2500)
console.log((await page.locator('main').innerText()).split('\n').filter(Boolean).slice(0, 12).map((l) => '   ' + l).join('\n'))
await shot('93-rate-list')

// The star control is a row of buttons; pick the 4th star.
const stars = page.locator('button[aria-label*="star" i]')
const count = await stars.count()
console.log(`   star buttons: ${count}`)
if (!count) {
  console.log('   nothing ratable on the page')
  await browser.close()
  process.exit(1)
}

await stars.nth(3).click() // 4 of 5
await page.waitForTimeout(1200)
await shot('94-rate-stars-selected')

const review = page.getByRole('textbox').first()
if (await review.count()) {
  await review.fill('Well organised, good talks and an easy check-in. Would attend again.')
  await page.waitForTimeout(500)
}

const submit = page.getByRole('button', { name: /Submit|Save|Rate|Post/i })
console.log(`   submit controls: ${(await submit.allInnerTexts()).join(' | ')}`)
await submit.first().click()
await page.waitForTimeout(5000)
await shot('95-rate-submitted')

console.log('\n=== after submit ===')
console.log((await page.locator('main').innerText()).split('\n').filter(Boolean).slice(0, 14).map((l) => '   ' + l).join('\n'))

// Confirm it persisted, straight from the API.
const mine = await page.evaluate(async () => {
  const t = localStorage.getItem('ec.token')
  const r = await fetch('/api/v1/ratings/me', { headers: { Authorization: `Bearer ${t}` } })
  return { status: r.status, body: await r.text() }
})
console.log(`\nGET /api/v1/ratings/me -> HTTP ${mine.status}`)
console.log('   ' + mine.body.slice(0, 400))

console.log(`\n=== rating api calls ===\n${api.join('\n')}`)
await browser.close()
