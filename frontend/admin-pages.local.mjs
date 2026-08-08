import { chromium } from '@playwright/test'

const APP = 'http://localhost:4200'
const browser = await chromium.launch({ headless: !process.env.HEADED, slowMo: Number(process.env.SLOW_MO ?? 0) })
const page = await browser.newPage({ viewport: { width: 1440, height: 1000 } })
page.on('response', (r) => {
  const u = new URL(r.url())
  if (u.pathname.startsWith('/api')) console.log(`   ${r.request().method()} ${r.status()} ${u.pathname}`)
})

await page.goto(`${APP}/login`)
await page.getByLabel('Email').fill(process.env.EMAIL)
await page.getByLabel('Password').fill(process.env.PASSWORD)
await page.getByRole('button', { name: 'Sign in' }).click()
await page.waitForURL((u) => !u.pathname.includes('/login'), { timeout: 30000 })

for (const [name, path, file] of [
  ['Bookings', '/admin/bookings', '89-admin-bookings'],
  ['Payments', '/admin/payments', '90-admin-payments'],
]) {
  console.log(`\n=== ${name} ===`)
  await page.goto(APP + path)
  // Wait for the loading state to actually clear, not a fixed timeout.
  await page
    .getByText(/Loading/)
    .first()
    .waitFor({ state: 'detached', timeout: 40000 })
    .catch(() => console.log('   (still loading after 40s)'))
  await page.waitForTimeout(1500)
  console.log(`   rows: ${await page.locator('tbody tr').count()}`)
  console.log(
    (await page.locator('main').innerText()).split('\n').filter(Boolean).slice(0, 14).map((l) => '     ' + l).join('\n'),
  )
  await page.screenshot({ path: `./drive-shots.local/${file}.png`, fullPage: true })
}
await browser.close()
