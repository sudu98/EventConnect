// Demonstrates that the /admin console is gated — in the browser and at the API.
import { chromium } from '@playwright/test'

const BASE = 'http://localhost:8080'
const APP = 'http://localhost:4200'
const ADMIN_ROUTES = ['/admin', '/admin/users', '/admin/organizers', '/admin/payments']

const browser = await chromium.launch({
  headless: !process.env.HEADED,
  slowMo: Number(process.env.SLOW_MO ?? 0),
})

const signIn = async (page, email, password) => {
  await page.goto(`${APP}/login`)
  await page.getByLabel('Email').fill(email)
  await page.getByLabel('Password').fill(password)
  await page.getByRole('button', { name: 'Sign in' }).click()
  await page.waitForURL((u) => !u.pathname.includes('/login'), { timeout: 30000 })
}

const probe = async (page, label) => {
  console.log(`\n--- ${label} ---`)
  for (const route of ADMIN_ROUTES) {
    await page.goto(APP + route)
    await page.waitForTimeout(2500)
    const landed = new URL(page.url()).pathname
    const heading = await page.locator('h1').first().innerText().catch(() => '(none)')
    const blocked = landed !== route
    console.log(`   ${route.padEnd(20)} -> ${landed.padEnd(16)} ${blocked ? 'BLOCKED' : 'ALLOWED'}  h1="${heading}"`)
  }
}

/* 1. Signed out */
const anon = await browser.newPage({ viewport: { width: 1440, height: 900 } })
await probe(anon, 'signed out')
await anon.screenshot({ path: './drive-shots.local/70-admin-anon.png', fullPage: true })
await anon.close()

/* 2. Attendee */
const att = await browser.newPage({ viewport: { width: 1440, height: 900 } })
await signIn(att, 'sudeep@test.com', 'Sudeep@1')
await probe(att, 'signed in as ATTENDEE')
await att.screenshot({ path: './drive-shots.local/71-admin-attendee.png', fullPage: true })
await att.close()

/* 3. Organizer */
const org = await browser.newPage({ viewport: { width: 1440, height: 900 } })
await signIn(org, 'sudeep@organizer.com', 'Sudeep@1')
await probe(org, 'signed in as ORGANIZER')
await org.screenshot({ path: './drive-shots.local/72-admin-organizer.png', fullPage: true })
await org.close()

await browser.close()

/* 4. The API behind it, bypassing the UI entirely */
console.log('\n--- admin-only API endpoints, called with an ATTENDEE token ---')
const login = await fetch(`${BASE}/api/v1/auth/login`, {
  method: 'POST',
  headers: { 'Content-Type': 'application/json' },
  body: JSON.stringify({ email: 'sudeep@test.com', password: 'Sudeep@1' }),
})
const token = (await login.json()).data.accessToken
for (const ep of ['/api/v1/payments/all?page=0&size=5', '/api/v1/user/admin/get-users?page=0&size=5']) {
  const r = await fetch(BASE + ep, { headers: { Authorization: `Bearer ${token}` } })
  console.log(`   GET ${ep.split('?')[0].padEnd(34)} -> HTTP ${r.status}`)
}
