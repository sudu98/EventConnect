import { chromium } from '@playwright/test'

const APP = 'http://localhost:4200'
const browser = await chromium.launch({
  headless: !process.env.HEADED,
  slowMo: Number(process.env.SLOW_MO ?? 0),
})
const page = await browser.newPage({ viewport: { width: 1440, height: 1000 } })

page.on('request', (r) => {
  if (r.url().includes('/status')) console.log(`   -> ${r.method()} ${new URL(r.url()).pathname}\n      auth header: ${r.headers().authorization ? r.headers().authorization.slice(0, 30) + '…' : 'MISSING'}\n      body: ${r.postData()}`)
})
page.on('response', async (r) => {
  if (r.url().includes('/status')) {
    console.log(`   <- HTTP ${r.status()}`)
    console.log(`      ${(await r.text().catch(() => '')).slice(0, 300)}`)
  }
})

await page.goto(`${APP}/login`)
await page.getByLabel('Email').fill(process.env.EMAIL)
await page.getByLabel('Password').fill(process.env.PASSWORD)
await page.getByRole('button', { name: 'Sign in' }).click()
await page.waitForURL((u) => !u.pathname.includes('/login'), { timeout: 30000 })

const session = await page.evaluate(() => localStorage.getItem('ec.session'))
console.log(`   session in browser: ${session}`)

await page.goto(`${APP}/admin/organizers`)
await page.locator('tbody tr').first().waitFor({ timeout: 25000 })
await page.waitForTimeout(1500)

const activate = page.getByRole('button', { name: 'Activate' })
console.log(`   ${await activate.count()} pending organizer(s)`)
if (await activate.count()) {
  await activate.first().click()
  await page.waitForTimeout(5000)
  await page.screenshot({ path: './drive-shots.local/88-approve-result.png', fullPage: true })
  const statuses = await page.locator('tbody tr').allInnerTexts()
  console.log('   statuses now:')
  statuses.slice(0, 4).forEach((s) => console.log('     ' + s.replace(/\s+/g, ' ').slice(0, 120)))
}
await browser.close()
