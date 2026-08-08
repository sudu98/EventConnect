import { chromium } from '@playwright/test'

const APP = 'http://localhost:4200'
const browser = await chromium.launch({ headless: true })
const page = await browser.newPage({ viewport: { width: 1440, height: 1000 } })
page.on('console', (m) => console.log(`   console.${m.type()}: ${m.text().slice(0, 250)}`))
page.on('pageerror', (e) => console.log(`   PAGE ERROR: ${e.message}`))
page.on('request', (r) => {
  const u = new URL(r.url())
  if (u.pathname.startsWith('/api')) console.log(`   -> ${r.method()} ${u.pathname}`)
})

await page.goto(`${APP}/login`)
await page.getByLabel('Email').fill(process.env.EMAIL)
await page.getByLabel('Password').fill(process.env.PASSWORD)
await page.getByRole('button', { name: 'Sign in' }).click()
await page.waitForURL((u) => !u.pathname.includes('/login'), { timeout: 30000 })

console.log('\n--- localStorage pending payment before ---')
console.log('   ' + (await page.evaluate(() => localStorage.getItem('ec.pendingPayment'))))

console.log('\n--- goto /payment/result?pidx=demo ---')
await page.goto(`${APP}/payment/result?pidx=demo-pidx&status=Completed`)
await page.waitForTimeout(9000)
console.log('\n--- rendered ---')
console.log((await page.locator('body').innerText()).split('\n').filter(Boolean).slice(0, 12).map((l) => '   ' + l).join('\n'))
await browser.close()
