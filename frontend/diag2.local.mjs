import { chromium } from '@playwright/test'

const APP = 'http://localhost:4200'
const browser = await chromium.launch({ headless: true })
const page = await browser.newPage({ viewport: { width: 1440, height: 1000 } })
page.on('console', (m) => console.log(`   console.${m.type()}: ${m.text().slice(0, 200)}`))
page.on('pageerror', (e) => console.log(`   PAGE ERROR: ${e.message}`))
page.on('response', (r) => {
  const u = new URL(r.url())
  if (u.pathname.startsWith('/api')) console.log(`   ${r.request().method()} ${r.status()} ${u.pathname}${u.search}`)
})

await page.goto(`${APP}/login`)
await page.getByLabel('Email').fill(process.env.EMAIL)
await page.getByLabel('Password').fill(process.env.PASSWORD)
await page.getByRole('button', { name: 'Sign in' }).click()
await page.waitForURL(/\/organizer/, { timeout: 30000 })
console.log('\n--- navigating to /organizer/events ---')
await page.goto(`${APP}/organizer/events`)
await page.waitForTimeout(25000)
console.log('\n--- page text ---')
console.log((await page.locator('body').innerText()).split('\n').filter(Boolean).slice(0, 20).join('\n'))
await browser.close()
