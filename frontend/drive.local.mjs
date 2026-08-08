// Temporary driver: launches the real app in Chromium and exercises the public
// flow end-to-end against the running Spring Boot backend.
import { chromium } from '@playwright/test'
import { mkdirSync } from 'node:fs'

const BASE = 'http://localhost:4200'
const SHOTS = process.env.SHOT_DIR ?? './drive-shots.local'
mkdirSync(SHOTS, { recursive: true })

const consoleErrors = []
const apiCalls = []
const failed = []

const browser = await chromium.launch()
const page = await browser.newPage({ viewport: { width: 1440, height: 900 } })

page.on('console', (m) => {
  if (m.type() === 'error') consoleErrors.push(m.text())
})
page.on('requestfailed', (r) => failed.push(`${r.method()} ${r.url()} — ${r.failure()?.errorText}`))
page.on('response', (r) => {
  const u = new URL(r.url())
  if (u.pathname.startsWith('/api')) apiCalls.push(`${r.status()} ${u.pathname}${u.search}`)
})

const step = async (name, path, settle) => {
  await page.goto(BASE + path, { waitUntil: 'domcontentloaded' })
  if (settle) await settle()
  await page.waitForTimeout(1500)
  const file = `${SHOTS}/${name}.png`
  await page.screenshot({ path: file, fullPage: true })
  console.log(`[shot] ${name} -> ${file}  (title: ${await page.title()})`)
}

await step('01-home', '/', async () => {
  await page.waitForResponse((r) => r.url().includes('/api/v1/events'), { timeout: 20000 }).catch(() => {})
})

await step('02-events', '/events', async () => {
  await page.waitForResponse((r) => r.url().includes('/api/v1/events'), { timeout: 20000 }).catch(() => {})
})

await step('03-login', '/login')

// Prove the form is interactive and the backend answers a real auth attempt.
await page.fill('input[type="email"], input[name="email"]', 'nobody@example.com')
await page.fill('input[type="password"], input[name="password"]', 'wrong-password')
await page.click('button[type="submit"]')
await page.waitForTimeout(2500)
await page.screenshot({ path: `${SHOTS}/04-login-rejected.png`, fullPage: true })
console.log('[shot] 04-login-rejected')

await browser.close()

const line = (t, a) => console.log(`\n=== ${t} (${a.length}) ===\n` + (a.length ? a.join('\n') : '(none)'))
line('API responses', [...new Set(apiCalls)])
line('Failed requests', failed)
line('Console errors', consoleErrors)
