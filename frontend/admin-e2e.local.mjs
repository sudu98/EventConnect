// Walks the whole admin console in a real browser against the live backend.
import { chromium } from '@playwright/test'
import { mkdirSync } from 'node:fs'

const APP = 'http://localhost:4200'
const SHOTS = './drive-shots.local'
mkdirSync(SHOTS, { recursive: true })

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

const shot = async (n) => {
  await page.screenshot({ path: `${SHOTS}/${n}.png`, fullPage: true })
  console.log(`   [shot] ${n}`)
}
const step = (n) => console.log(`\n=== ${n} ===`)
const dump = async (lines = 22) => {
  // Tables settle after the fetch; wait for real content before reading.
  await page.locator('tbody tr, [class*="grid"]').first().waitFor({ timeout: 25000 }).catch(() => {})
  await page.waitForTimeout(1200)
  const t = await page.locator('main').first().innerText().catch(() => '')
  console.log(t.split('\n').filter(Boolean).slice(0, lines).map((l) => '     ' + l).join('\n'))
}

step('Sign in as ADMIN')
await page.goto(`${APP}/login`)
await page.getByLabel('Email').fill(process.env.EMAIL)
await page.getByLabel('Password').fill(process.env.PASSWORD)
await page.getByRole('button', { name: 'Sign in' }).click()
await page.waitForURL((u) => !u.pathname.includes('/login'), { timeout: 30000 })
console.log(`   landed on ${page.url()}`)
await shot('80-admin-dashboard')
await dump()

for (const [name, path, file] of [
  ['Users', '/admin/users', '81-admin-users'],
  ['Organizers', '/admin/organizers', '82-admin-organizers'],
  ['Categories', '/admin/categories', '83-admin-categories'],
  ['Venues', '/admin/venues', '84-admin-venues'],
  ['Bookings', '/admin/bookings', '85-admin-bookings'],
  ['Payments', '/admin/payments', '86-admin-payments'],
]) {
  step(name)
  await page.goto(APP + path)
  await dump()
  const rows = await page.locator('tbody tr').count()
  console.log(`   rows: ${rows}`)
  await shot(file)
}

/* ---- a real mutation: approve a pending organizer ---- */
step('Approve a pending organizer')
await page.goto(`${APP}/admin/organizers`)
await page.locator('tbody tr').first().waitFor({ timeout: 25000 }).catch(() => {})
await page.waitForTimeout(1500)

const approve = page.getByRole('button', { name: /Approve|Activate/i })
if (await approve.count()) {
  const before = await page.locator('tbody').innerText()
  console.log(`   ${await approve.count()} organizer(s) awaiting approval`)
  await approve.first().click()
  await page.waitForTimeout(4000)
  await shot('87-admin-organizer-approved')
  const after = await page.locator('tbody').innerText()
  console.log(`   table changed: ${before !== after}`)
  console.log(after.split('\n').filter(Boolean).slice(0, 14).map((l) => '     ' + l).join('\n'))
} else {
  console.log('   no approve control found; controls present:')
  console.log('   ' + [...new Set(await page.locator('tbody button').allInnerTexts())].join(' | '))
}

await browser.close()
console.log(`\n=== ${api.length} /api calls ===\n${[...new Set(api)].join('\n')}`)
console.log(`\n=== failures (${failures.length}) ===\n${failures.length ? [...new Set(failures)].join('\n') : '(none)'}`)
