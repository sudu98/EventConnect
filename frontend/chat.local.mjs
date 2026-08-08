// Opens the chat widget as a signed-in user and sends one message.
import { chromium } from '@playwright/test'

const BASE = 'http://localhost:4200'
const browser = await chromium.launch({
  headless: !process.env.HEADED,
  slowMo: Number(process.env.SLOW_MO ?? 0),
})
const page = await browser.newPage({ viewport: { width: 1440, height: 1000 } })
page.on('response', (r) => {
  const u = new URL(r.url())
  if (u.pathname.startsWith('/api/v1/chat')) console.log(`${r.request().method()} ${r.status()} ${u.pathname}`)
})

await page.goto(`${BASE}/login`)
await page.getByLabel('Email').fill(process.env.EMAIL)
await page.getByLabel('Password').fill(process.env.PASSWORD)
await page.getByRole('button', { name: 'Sign in' }).click()
await page.waitForURL(/\/organizer|\/my|\/admin|\/$/, { timeout: 30000 })

await page.goto(BASE)
await page.getByRole('button', { name: 'Open assistant' }).click()
await page.waitForTimeout(1000)

const box = page.getByRole('textbox').last()
await box.fill('What events are coming up?')
await box.press('Enter')
await page.waitForTimeout(6000)

await page.screenshot({ path: './drive-shots.local/40-chat.png', fullPage: false })
console.log('[shot] 40-chat')
console.log('--- conversation ---')
console.log(await page.locator('[class*="overflow-y"]').last().innerText())

await browser.close()
