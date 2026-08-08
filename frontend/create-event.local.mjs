// Publishes an event end-to-end through the real UI against the live backend.
import { chromium } from '@playwright/test'
import { mkdirSync, writeFileSync } from 'node:fs'
import { deflateSync } from 'node:zlib'

const BASE = 'http://localhost:4200'
const SHOTS = './drive-shots.local'
mkdirSync(SHOTS, { recursive: true })

const EMAIL = process.env.EMAIL
const PASSWORD = process.env.PASSWORD

/* ---------- minimal PNG encoder so the uploads are real image files ---------- */
const crcTable = Array.from({ length: 256 }, (_, n) => {
  let c = n
  for (let k = 0; k < 8; k++) c = c & 1 ? 0xedb88320 ^ (c >>> 1) : c >>> 1
  return c >>> 0
})
const crc32 = (buf) => {
  let c = 0xffffffff
  for (const b of buf) c = crcTable[(c ^ b) & 0xff] ^ (c >>> 8)
  return (c ^ 0xffffffff) >>> 0
}
const chunk = (type, data) => {
  const len = Buffer.alloc(4)
  len.writeUInt32BE(data.length)
  const body = Buffer.concat([Buffer.from(type, 'ascii'), data])
  const crc = Buffer.alloc(4)
  crc.writeUInt32BE(crc32(body))
  return Buffer.concat([len, body, crc])
}
function png(path, w, h, [r, g, b]) {
  const ihdr = Buffer.alloc(13)
  ihdr.writeUInt32BE(w, 0)
  ihdr.writeUInt32BE(h, 4)
  ihdr[8] = 8
  ihdr[9] = 2
  const raw = Buffer.alloc(h * (1 + w * 3))
  for (let y = 0; y < h; y++) {
    const off = y * (1 + w * 3)
    raw[off] = 0
    for (let x = 0; x < w; x++) {
      const p = off + 1 + x * 3
      raw[p] = (r + x * 0.2) & 0xff
      raw[p + 1] = (g + y * 0.2) & 0xff
      raw[p + 2] = b & 0xff
    }
  }
  writeFileSync(
    path,
    Buffer.concat([
      Buffer.from([0x89, 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a]),
      chunk('IHDR', ihdr),
      chunk('IDAT', deflateSync(raw)),
      chunk('IEND', Buffer.alloc(0)),
    ]),
  )
  return path
}
const eventImg = png(`${SHOTS}/event.png`, 600, 600, [30, 100, 180])
const bannerImg = png(`${SHOTS}/banner.png`, 1280, 720, [120, 60, 160])

/* ------------------------------------------------------------- event data */
const stamp = Date.now().toString().slice(-6)
const EVENT_TITLE = process.env.TITLE ?? `Kathmandu Dev Meetup ${stamp}`
// Negative offsets create an already-finished event (needed to exercise rating,
// which the backend only allows once an event is under way).
const START_DAYS = Number(process.env.START_DAYS ?? 45)
const END_DAYS = Number(process.env.END_DAYS ?? 45)
const pad = (n) => String(n).padStart(2, '0')
const at = (daysAhead, hour) => {
  const d = new Date(Date.now() + daysAhead * 864e5)
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}T${pad(hour)}:00`
}

/* ------------------------------------------------------------------ drive */
// HEADED=1 opens a real window; SLOW_MO paces each action so it is watchable.
const browser = await chromium.launch({
  headless: !process.env.HEADED,
  slowMo: Number(process.env.SLOW_MO ?? 0),
  args: process.env.HEADED ? ['--start-maximized'] : [],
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

// 1. Sign in.
await page.goto(`${BASE}/login`)
await page.getByLabel('Email').fill(EMAIL)
await page.getByLabel('Password').fill(PASSWORD)
await page.getByRole('button', { name: 'Sign in' }).click()
await page.waitForURL(/\/organizer/, { timeout: 30000 })
console.log(`signed in -> ${page.url()}`)

// 2. Open the create-event form.
await page.goto(`${BASE}/organizer/events/new`)
await page.waitForSelector('label:has-text("Title")', { timeout: 30000 })
await shot('20-event-form-empty')

// 3. Fill it in.
await page.getByLabel('Title').fill(EVENT_TITLE)
await page.getByLabel('Description').fill(
  'A hands-on evening for Kathmandu developers: lightning talks, live demos and open networking. Published end-to-end through the EventConnect UI.',
)
await page.getByLabel('Category').selectOption({ index: 1 })
await page.getByLabel('Venue').selectOption({ index: 1 })
await page.locator('#start').fill(at(START_DAYS, 10))
await page.locator('#end').fill(at(END_DAYS, 18))
await page.getByLabel('Ticket limit').fill('120')
await page.getByLabel('Base price (NPR)').fill('1450')
await page.getByLabel('Event image').setInputFiles(eventImg)
await page.getByLabel('Banner image').setInputFiles(bannerImg)
await shot('21-event-form-filled')

const category = await page.getByLabel('Category').inputValue()
const venue = await page.getByLabel('Venue').inputValue()
console.log(`submitting "${EVENT_TITLE}"  categoryId=${category} venueId=${venue}`)

// 4. Publish.
await page.getByRole('button', { name: 'Publish event' }).click()
const outcome = await Promise.race([
  page.waitForURL('**/organizer/events', { timeout: 90000 }).then(() => 'navigated'),
  page.waitForSelector('[role="alert"]', { timeout: 90000 }).then(() => 'error'),
])
await page.waitForTimeout(3000)
await shot('22-after-publish')

if (outcome === 'error') {
  console.log('SUBMIT ERROR: ' + (await page.locator('[role="alert"]').first().innerText()))
} else {
  console.log(`PUBLISHED: "${EVENT_TITLE}"`)
  // The list mounts in a loading state; wait for the row itself, not a bare count.
  await page
    .getByText(EVENT_TITLE)
    .first()
    .waitFor({ timeout: 30000 })
    .then(() => console.log('visible in organizer list: true'))
    .catch(() => console.log('visible in organizer list: false (not rendered in 30s)'))
  await shot('23-organizer-events-list')
}

await browser.close()
console.log('\n=== /api calls ===\n' + api.join('\n'))
console.log(`\nEVENT_TITLE=${EVENT_TITLE}`)
