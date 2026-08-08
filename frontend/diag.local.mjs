import { chromium } from '@playwright/test'

const BASE = 'http://localhost:4200'
const EMAIL = process.env.EMAIL
const PASSWORD = 'Test@1234'

const browser = await chromium.launch()
const page = await browser.newPage({ viewport: { width: 1440, height: 1000 } })
page.on('response', (r) => {
  const u = new URL(r.url())
  if (u.pathname.startsWith('/api')) console.log(`${r.request().method()} ${r.status()} ${u.pathname}${u.search}`)
})
page.on('console', (m) => { if (m.type() === 'error') console.log('CONSOLE ERROR: ' + m.text()) })

await page.goto(`${BASE}/login`)
await page.getByLabel('Email').fill(EMAIL)
await page.getByLabel('Password').fill(PASSWORD)
await page.getByRole('button', { name: 'Sign in' }).click()
await page.waitForTimeout(5000)
console.log('\nURL after login: ' + page.url())

await page.goto(`${BASE}/organizer/profile`)
await page.waitForTimeout(6000)
console.log('URL: ' + page.url())
console.log('--- visible text ---')
console.log((await page.locator('body').innerText()).slice(0, 2000))
console.log('--- labels present ---')
console.log(await page.locator('label').allInnerTexts())
await page.screenshot({ path: './drive-shots.local/diag.png', fullPage: true })
await browser.close()
