// Exercises the organizer edit + delete event flows through the real UI.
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
page.on('response', (r) => {
  const u = new URL(r.url())
  if (u.pathname.startsWith('/api')) api.push(`${r.request().method()} ${r.status()} ${u.pathname}`)
})
const shot = async (n) => {
  await page.screenshot({ path: `${SHOTS}/${n}.png`, fullPage: true })
  console.log(`[shot] ${n}`)
}

// Reads the rendered table so assertions are about what the user actually sees.
const rows = async () =>
  page.locator('tbody tr').evaluateAll((trs) =>
    trs.map((tr) => {
      const c = tr.querySelectorAll('td')
      return {
        title: c[0]?.querySelector('p')?.textContent?.trim(),
        schedule: c[1]?.textContent?.trim(),
        price: c[2]?.textContent?.trim(),
        status: c[3]?.textContent?.trim(),
      }
    }),
  )

const openList = async () => {
  await page.goto(`${BASE}/organizer/events`)
  // The list renders "No events yet" while organizerId is still null (the
  // profile is resolved separately), so wait for real rows before reading.
  await page
    .locator('tbody tr')
    .first()
    .waitFor({ timeout: 30000 })
    .catch(() => console.log('  (list still empty after 30s)'))
}

/* ------------------------------------------------------------------ sign in */
await page.goto(`${BASE}/login`)
await page.getByLabel('Email').fill(EMAIL)
await page.getByLabel('Password').fill(PASSWORD)
await page.getByRole('button', { name: 'Sign in' }).click()
const signedIn = await Promise.race([
  page.waitForURL(/\/organizer/, { timeout: 30000 }).then(() => 'ok'),
  page.waitForSelector('[role="alert"]', { timeout: 30000 }).then(() => 'error'),
]).catch(() => 'timeout')
if (signedIn !== 'ok') {
  await shot('30-login-failed')
  console.log(`LOGIN ${signedIn} at ${page.url()}`)
  console.log((await page.locator('body').innerText()).slice(0, 800))
  await browser.close()
  process.exit(1)
}

await openList()
const before = await rows()
console.log('--- events before ---')
before.forEach((r) => console.log(`  ${r.title} | ${r.price} | ${r.status}`))
await shot('30-list-before')

if (before.length < 2) {
  console.log('need at least 2 events to demo edit + delete')
  await browser.close()
  process.exit(1)
}

/* --------------------------------------------------------------------- EDIT */
const editTarget = before[0].title
const NEW_TITLE = `${editTarget} (edited)`
console.log(`\n=== EDIT: "${editTarget}" ===`)

await page.getByLabel(`Edit ${editTarget}`).click()
await page.waitForURL(/\/organizer\/events\/\d+\/edit/, { timeout: 30000 })
await page.waitForSelector('text=Edit event', { timeout: 30000 })
await shot('31-edit-form-loaded')

// Confirm the form arrives pre-populated rather than blank.
console.log(`  prefilled title:  "${await page.getByLabel('Title').inputValue()}"`)
console.log(`  prefilled limit:  ${await page.getByLabel('Ticket limit').inputValue()}`)
console.log(`  prefilled price:  ${await page.getByLabel('Base price (NPR)').inputValue()}`)

await page.getByLabel('Title').fill(NEW_TITLE)
await page.getByLabel('Description').fill(
  'Updated through the EventConnect UI: new title, higher ticket limit and a revised price.',
)
await page.getByLabel('Ticket limit').fill('250')
await page.getByLabel('Base price (NPR)').fill('1999')
await shot('32-edit-form-changed')

await page.getByRole('button', { name: 'Save changes' }).click()
const editOutcome = await Promise.race([
  page.waitForURL('**/organizer/events', { timeout: 60000 }).then(() => 'saved'),
  page.waitForSelector('[role="alert"]', { timeout: 60000 }).then(() => 'error'),
])
if (editOutcome === 'error') {
  console.log('  EDIT FAILED: ' + (await page.locator('[role="alert"]').first().innerText()))
} else {
  await page
    .getByText(NEW_TITLE)
    .first()
    .waitFor({ timeout: 30000 })
    .catch(() => {})
  const after = await rows()
  const hit = after.find((r) => r.title === NEW_TITLE)
  console.log(`  saved. row now: ${hit ? `${hit.title} | ${hit.price} | ${hit.status}` : 'NOT FOUND'}`)
  await shot('33-list-after-edit')
}

/* ------------------------------------------------------------------- DELETE */
await openList()
const current = await rows()
const delTarget = current.find((r) => r.title !== NEW_TITLE)?.title ?? current[0].title
console.log(`\n=== DELETE: "${delTarget}" ===`)

await page.getByLabel(`Delete ${delTarget}`).click()
await page.waitForSelector('text=Delete "', { timeout: 15000 })
await shot('34-delete-confirm')
console.log(`  modal: ${(await page.locator('[role="dialog"], .fixed').first().innerText()).split('\n').slice(0, 2).join(' / ')}`)

await page.getByRole('button', { name: 'Delete event' }).click()
await page.waitForTimeout(4000)
await shot('35-after-delete')

const afterDelete = await rows()
console.log('--- events after delete ---')
afterDelete.forEach((r) => console.log(`  ${r.title} | ${r.price} | ${r.status}`))
const stillListed = afterDelete.find((r) => r.title === delTarget)
console.log(`  "${delTarget}" still in organizer list: ${Boolean(stillListed)}${stillListed ? ` (status ${stillListed.status})` : ''}`)

await browser.close()
console.log('\n=== /api calls ===\n' + api.join('\n'))
console.log(`\nEDITED_TITLE=${NEW_TITLE}\nDELETED_TITLE=${delTarget}`)
