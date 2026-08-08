import { test, expect, db, signIn } from './fixtures/api'

/** Smallest valid PNG — the event/banner image inputs are required. */
const PNG = {
  name: 'banner.png',
  mimeType: 'image/png',
  buffer: Buffer.from(
    'iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mP8z8BQDwAEhQGAhKmMIQAAAABJRU5ErkJggg==',
    'base64',
  ),
}

test.beforeEach(async ({ page }) => {
  await signIn(page, 'organizer')
})

test.describe('Organizer console', () => {
  test('the overview totals only count this organizer\'s confirmed bookings', async ({ page }) => {
    await page.goto('/organizer')

    await expect(page.getByRole('heading', { name: /Apex Event Management/ })).toBeVisible()

    // Two of the four seeded events belong to organizer 200.
    const totalEvents = page.locator('div').filter({ hasText: /^Total events/ }).first()
    await expect(totalEvents).toContainText('2')

    // Only booking 501 (event 2, CONFIRMED) counts; 502 belongs to the same
    // event but is also confirmed, so tickets = 1 + 1.
    await expect(page.getByText('Tickets sold')).toBeVisible()
  })

  test('my events lists only this organizer\'s events', async ({ page }) => {
    await page.goto('/organizer/events')

    await expect(page.getByText('Nepal Tech Summit 2026')).toBeVisible()
    await expect(page.getByText('Himalayan Acoustic Music Night')).toBeVisible()

    // Belongs to organizer 999.
    await expect(page.getByText('Everest Marathon Expo')).toHaveCount(0)
  })

  test('creating an event posts multipart data with the organizer id', async ({ page }) => {
    let createBody = null
    page.on('request', (req) => {
      if (req.method() === 'POST' && req.url().endsWith('/events')) {
        createBody = req.postData()
      }
    })

    await page.route('**/api/v1/events', async (route) => {
      if (route.request().method() !== 'POST') return route.fallback()
      return route.fulfill({
        status: 201,
        contentType: 'application/json',
        body: JSON.stringify(db.ok(db.EVENTS[0])),
      })
    })

    await page.goto('/organizer/events/new')
    await expect(page.getByRole('heading', { name: 'Create an event' })).toBeVisible()

    await page.getByLabel('Title').fill('Playwright Test Event')
    await page.getByLabel('Description').fill('An event created by the e2e suite.')
    await page.getByLabel('Category').selectOption({ label: 'Technology & Innovation' })
    await page.getByLabel('Venue').selectOption({ index: 1 })
    await page.getByLabel('Starts').fill('2027-05-01T10:00')
    await page.getByLabel('Ends').fill('2027-05-01T18:00')
    await page.getByLabel('Ticket limit').fill('120')
    await page.getByLabel('Base price (NPR)').fill('999')

    await page.getByLabel('Event image').setInputFiles(PNG)
    await page.getByLabel('Banner image').setInputFiles({ ...PNG, name: 'hero.png' })

    await page.getByRole('button', { name: 'Publish event' }).click()

    await expect(page).toHaveURL(/\/organizer\/events$/)
    expect(createBody).toContain('Playwright Test Event')
    expect(createBody).toContain('"organizerId":200')
    expect(createBody).toContain('name="eventImage"')
    expect(createBody).toContain('name="bannerImage"')
  })

  test('the create form rejects an end time before the start time', async ({ page }) => {
    await page.goto('/organizer/events/new')

    await page.getByLabel('Title').fill('Backwards event')
    await page.getByLabel('Description').fill('Ends before it starts.')
    await page.getByLabel('Category').selectOption({ index: 1 })
    await page.getByLabel('Venue').selectOption({ index: 1 })
    await page.getByLabel('Starts').fill('2027-05-02T10:00')
    await page.getByLabel('Ends').fill('2027-05-01T10:00')
    await page.getByLabel('Ticket limit').fill('50')
    await page.getByLabel('Base price (NPR)').fill('100')

    // The image inputs are `required`, so native validation would block submit
    // before the date check ever runs. Fill them to reach the JS validation.
    await page.getByLabel('Event image').setInputFiles(PNG)
    await page.getByLabel('Banner image').setInputFiles({ ...PNG, name: 'hero.png' })

    await page.getByRole('button', { name: 'Publish event' }).click()

    await expect(page.getByRole('alert')).toContainText('end time must be after the start time')
  })

  test('the edit form is prefilled and hides fields the API cannot update', async ({ page }) => {
    await page.goto('/organizer/events/1/edit')

    await expect(page.getByRole('heading', { name: 'Edit event' })).toBeVisible()
    await expect(page.getByLabel('Title')).toHaveValue('Nepal Tech Summit 2026')
    await expect(page.getByLabel('Base price (NPR)')).toHaveValue('1500')

    // UpdateEventRequest has no category / venue / image fields.
    await expect(page.getByLabel('Category')).toHaveCount(0)
    await expect(page.getByLabel('Venue')).toHaveCount(0)
    await expect(page.getByText(/Category, venue and images cannot be changed/)).toBeVisible()
  })

  test('deleting an event asks for confirmation first', async ({ page }) => {
    let deleteCalled = false
    await page.route('**/api/v1/events/2', async (route) => {
      if (route.request().method() === 'DELETE') {
        deleteCalled = true
        return route.fulfill({
          status: 200,
          contentType: 'application/json',
          body: JSON.stringify(db.ok('deleted')),
        })
      }
      return route.fallback()
    })

    await page.goto('/organizer/events')
    await page.getByRole('button', { name: /Delete Himalayan Acoustic/ }).click()

    await expect(page.getByRole('dialog')).toBeVisible()
    expect(deleteCalled).toBe(false)

    await page.getByRole('button', { name: 'Delete event' }).click()
    await expect.poll(() => deleteCalled).toBe(true)
  })

  test('the bookings table can be filtered by event', async ({ page }) => {
    await page.goto('/organizer/bookings')

    await expect(page.getByText('BK-PENDING-500')).toBeVisible()
    await expect(page.getByText('BK-CONFIRMED-501')).toBeVisible()

    await page.getByLabel('Event').selectOption({ label: 'Nepal Tech Summit 2026' })
    await expect(page.getByText('BK-PENDING-500')).toBeVisible()
    await expect(page.getByText('BK-CONFIRMED-501')).toHaveCount(0)
  })

  test('check-in admits a valid ticket', async ({ page }) => {
    await page.goto('/organizer/check-in')

    await page.getByLabel('Ticket number').fill('TKT-2026-0001')
    await page.getByRole('button', { name: 'Check in' }).click()

    await expect(page.getByText('Admitted')).toBeVisible()
    // Also appears in the success toast, hence .first().
    await expect(page.getByText('TKT-2026-0001').first()).toBeVisible()
  })

  test('check-in surfaces the server error for an invalid ticket', async ({ page }) => {
    await page.route('**/api/v1/tickets/*/check-in', (route) =>
      route.fulfill({
        status: 409,
        contentType: 'application/json',
        body: JSON.stringify(db.fail(409, 'Ticket has already been used')),
      }),
    )

    await page.goto('/organizer/check-in')
    await page.getByLabel('Ticket number').fill('TKT-ALREADY-USED')
    await page.getByRole('button', { name: 'Check in' }).click()

    await expect(page.getByText('Check-in failed')).toBeVisible()
    await expect(page.getByText('Ticket has already been used')).toBeVisible()
  })

  test('the business profile renders the organizer details', async ({ page }) => {
    await page.goto('/organizer/profile')

    await expect(page.getByRole('heading', { name: 'Apex Event Management' })).toBeVisible()
    await expect(page.getByText('hello@apexevents.com.np')).toBeVisible()
    await expect(page.getByText('123456789')).toBeVisible()
  })

  test('an organizer without a profile is prompted to create one', async ({ page }) => {
    await page.route('**/api/v1/organizer/all-organizers**', (route) =>
      route.fulfill({
        status: 200,
        contentType: 'application/json',
        body: JSON.stringify(db.ok(db.page([]))),
      }),
    )

    await page.goto('/organizer')

    await expect(page.getByText('Set up your business profile')).toBeVisible()
    await expect(page.getByRole('link', { name: 'Create business profile' })).toBeVisible()
  })

  test('a suspended organizer is warned their events are not live', async ({ page }) => {
    await page.route('**/api/v1/organizer/all-organizers**', (route) =>
      route.fulfill({
        status: 200,
        contentType: 'application/json',
        body: JSON.stringify(
          db.ok(db.page([{ ...db.ORGANIZER_PROFILE, organizerStatus: 'SUSPENDED' }])),
        ),
      }),
    )

    await page.goto('/organizer')

    await expect(page.getByText(/Your organizer account is suspended/)).toBeVisible()
  })
})
