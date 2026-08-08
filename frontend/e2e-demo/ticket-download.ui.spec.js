import { test, expect } from '@playwright/test'
import { readFileSync, mkdirSync } from 'node:fs'
import { fileURLToPath } from 'node:url'
import { dirname, join } from 'node:path'

const here = dirname(fileURLToPath(import.meta.url))
const ids = JSON.parse(readFileSync(join(here, 'demo-ids.json'), 'utf8'))
const shots = join(here, 'screenshots')
const downloads = join(here, 'downloads')

/** Seeded by demo/SeedDemo.java so this spec always has something to download. */
const TICKET_NUMBER = 'TKT-PDFDEMO'

async function signIn(page, who) {
  await page.goto('/login')
  await page.getByLabel('Email').fill(ids.emails[who])
  await page.getByLabel('Password').fill(ids.password)
  await page.getByRole('button', { name: /sign in/i }).click()
  await expect(page.getByRole('link', { name: 'My tickets' }).first()).toBeVisible()
}

/**
 * Asserts the bytes really are a PDF.
 *
 * <p>Checking the magic number and the trailer matters here: the bug this
 * guards against produced a *file* every time — it was just a JSON error body,
 * or a truncated stream, wearing a .pdf name. Only the header and the EOF
 * marker distinguish a real document from that.
 */
function assertIsPdf(bytes, label) {
  expect(bytes.subarray(0, 5).toString('latin1'), `${label}: PDF magic number`).toBe('%PDF-')
  expect(bytes.subarray(-8).toString('latin1'), `${label}: EOF marker`).toContain('%%EOF')
  expect(bytes.length, `${label}: size`).toBeGreaterThan(500)
}

test.describe.configure({ mode: 'serial' })

test.beforeAll(() => {
  mkdirSync(downloads, { recursive: true })
})

test('the ticket is listed with its QR code', async ({ page }) => {
  await signIn(page, 'asha')
  await page.getByRole('link', { name: 'My tickets' }).first().click()
  await expect(page).toHaveURL(/\/my\/tickets$/)

  const card = page.getByText(TICKET_NUMBER).first()
  await expect(
    card,
    `No seeded ticket found. Run demo/SeedDemo.java to create ${TICKET_NUMBER}.`,
  ).toBeVisible()

  await page.screenshot({ path: join(shots, '6-my-tickets.png'), fullPage: true })
})

test('downloading from the ticket card produces a real PDF', async ({ page }) => {
  await signIn(page, 'asha')
  await page.goto('/my/tickets')
  await expect(page.getByText(TICKET_NUMBER).first()).toBeVisible()

  // Scoped to the card carrying this ticket number rather than the first card
  // on the page, so an extra ticket in the demo data cannot silently retarget
  // the assertion below.
  const card = page.locator('div').filter({ hasText: TICKET_NUMBER }).last()

  // The click triggers an <a download> pointed at a blob: URL, which the
  // browser treats as a genuine download — exactly the path a user takes.
  const [download] = await Promise.all([
    page.waitForEvent('download'),
    card.getByRole('button', { name: 'PDF', exact: true }).first().click(),
  ])

  expect(download.suggestedFilename()).toBe(`ticket-${TICKET_NUMBER}.pdf`)

  const saved = join(downloads, download.suggestedFilename())
  await download.saveAs(saved)
  const bytes = readFileSync(saved)
  assertIsPdf(bytes, 'card download')

  console.log(`\n  card button  → ${download.suggestedFilename()}  ${bytes.length} bytes  ${bytes.subarray(0, 8).toString('latin1')}`)
  console.log(`  saved to     → ${saved}`)
})

test('downloading from the enlarged ticket modal also works', async ({ page }) => {
  await signIn(page, 'asha')
  await page.goto('/my/tickets')

  await page.getByRole('button', { name: 'Enlarge QR code' }).first().click()
  await expect(page.getByRole('dialog')).toBeVisible()
  await page.screenshot({ path: join(shots, '7-ticket-modal.png'), fullPage: true })

  const [download] = await Promise.all([
    page.waitForEvent('download'),
    page.getByRole('button', { name: 'Download PDF' }).click(),
  ])

  const saved = join(downloads, `modal-${download.suggestedFilename()}`)
  await download.saveAs(saved)
  const bytes = readFileSync(saved)
  assertIsPdf(bytes, 'modal download')

  console.log(`  modal button → ${download.suggestedFilename()}  ${bytes.length} bytes`)
})

test('a download failure surfaces the real server message, not a generic one', async ({ page }) => {
  await signIn(page, 'asha')
  await page.goto('/my/tickets')
  await expect(page.getByText(TICKET_NUMBER).first()).toBeVisible()

  // Force the endpoint to fail. Before the fix, axios handed back the JSON
  // error wrapped in a Blob, so the toast read "Something went wrong" and the
  // real reason was invisible — which is what made this bug hard to pin down.
  await page.route('**/api/v1/tickets/*/pdf', (route) =>
    route.fulfill({
      status: 404,
      contentType: 'application/json',
      body: JSON.stringify({
        success: false,
        error: { statusCode: 404, error: 'Not Found', message: 'Ticket Not Found: TKT-PDFDEMO' },
      }),
    }),
  )

  await page.getByRole('button', { name: 'PDF', exact: true }).first().click()
  await expect(page.getByText('Ticket Not Found: TKT-PDFDEMO')).toBeVisible()

  console.log('  failure path → toast shows the server message verbatim')
  await page.screenshot({ path: join(shots, '8-download-error.png'), fullPage: true })
})
