// Verifies: (1) no "No events yet" flash before data arrives,
//           (2) the square eventImg thumbnail actually renders.
import { chromium } from '@playwright/test'

const APP = 'http://localhost:4200'
const browser = await chromium.launch({ headless: !process.env.HEADED, slowMo: 0 })
const page = await browser.newPage({ viewport: { width: 1440, height: 1000 } })

await page.goto(`${APP}/login`)
await page.getByLabel('Email').fill(process.env.EMAIL)
await page.getByLabel('Password').fill(process.env.PASSWORD)
await page.getByRole('button', { name: 'Sign in' }).click()
await page.waitForURL(/\/organizer/, { timeout: 30000 })

for (let run = 1; run <= 3; run++) {
  await page.goto(`${APP}/organizer/events`)
  // Sample aggressively through the whole load window: if the empty state is
  // rendered even for one frame before the rows arrive, we catch it here.
  let sawEmpty = false
  let sawLoading = false
  const deadline = Date.now() + 45000
  while (Date.now() < deadline) {
    const body = await page.locator('body').innerText().catch(() => '')
    if (body.includes('No events yet')) sawEmpty = true
    if (body.includes('Loading your events')) sawLoading = true
    if (await page.locator('tbody tr').count()) break
    await page.waitForTimeout(150)
  }
  const rows = await page.locator('tbody tr').count()
  console.log(`run ${run}: rows=${rows}  sawLoadingState=${sawLoading}  FLASHED_EMPTY=${sawEmpty}`)
}

// Thumbnails: confirm the img src is the square upload, and that it loaded.
// Images decode after the row mounts, so wait for them rather than sampling.
await page
  .waitForFunction(
    () => {
      const els = [...document.querySelectorAll('tbody tr img')]
      return els.length > 0 && els.every((e) => e.complete)
    },
    { timeout: 30000 },
  )
  .catch(() => console.log('   (images did not all settle in 30s)'))

const imgs = await page.locator('tbody tr img').evaluateAll((els) =>
  els.map((e) => ({
    src: e.getAttribute('src') ?? '',
    loaded: e.complete && e.naturalWidth > 0,
    w: e.naturalWidth,
    h: e.naturalHeight,
  })),
)
console.log(`\nthumbnails: ${imgs.length}`)
imgs.forEach((i) => {
  const kind = i.src.includes('/thumbnail/') || i.src.includes('/event/') ? 'eventImg' : i.src.includes('/banner/') ? 'banner' : 'other'
  console.log(`   loaded=${i.loaded} ${i.w}x${i.h} [${kind}] ${i.src.slice(0, 95)}`)
})

await page.screenshot({ path: './drive-shots.local/91-organizer-events-thumbs.png', fullPage: true })
await browser.close()
