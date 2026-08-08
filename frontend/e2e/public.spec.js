import { test, expect } from './fixtures/api'

test.describe('Public site', () => {
  test('home page renders hero, categories and upcoming events', async ({ page }) => {
    await page.goto('/')

    await expect(page).toHaveTitle('EventConnect')
    await expect(page.getByRole('heading', { name: 'Book your next experience' })).toBeVisible()

    // Category strip is driven by featured categories from the API. `exact`
    // keeps this off the event card, whose name also contains the category.
    await expect(
      page.getByRole('link', { name: 'Technology & Innovation', exact: true }),
    ).toBeVisible()

    // Upcoming section excludes the past/completed event.
    const upcoming = page.getByRole('heading', { name: 'Upcoming events' })
    await expect(upcoming).toBeVisible()
    await expect(page.getByRole('link', { name: /Nepal Tech Summit 2026/ })).toBeVisible()
    await expect(page.getByRole('link', { name: /Retro Film Festival/ })).toHaveCount(0)
  })

  test('hero search navigates to the events page with the query applied', async ({ page }) => {
    await page.goto('/')

    await page.getByLabel('Search events').first().fill('acoustic')
    await page.getByRole('button', { name: 'Search' }).click()

    await expect(page).toHaveURL(/\/events\?q=acoustic/)
    await expect(page.getByRole('link', { name: /Himalayan Acoustic Music Night/ })).toBeVisible()
    await expect(page.getByRole('link', { name: /Nepal Tech Summit/ })).toHaveCount(0)
  })

  test('browse page filters by category and clears back to the full list', async ({ page }) => {
    await page.goto('/events')
    await expect(page.getByRole('link', { name: /Nepal Tech Summit/ })).toBeVisible()

    await page.getByRole('button', { name: /Filters/ }).click()
    await page.getByLabel('Category').selectOption('Music & Concerts')

    await expect(page.getByRole('link', { name: /Himalayan Acoustic/ })).toBeVisible()
    await expect(page.getByRole('link', { name: /Nepal Tech Summit/ })).toHaveCount(0)
    await expect(page).toHaveURL(/category=Music/)

    await page.getByRole('button', { name: 'Clear filters' }).click()
    await expect(page.getByRole('link', { name: /Nepal Tech Summit/ })).toBeVisible()
  })

  test('browse page filters by location', async ({ page }) => {
    await page.goto('/events')

    await page.getByRole('button', { name: /Filters/ }).click()
    await page.getByLabel('Location').selectOption('Pokhara')

    await expect(page.getByRole('link', { name: /Himalayan Acoustic/ })).toBeVisible()
    await expect(page.getByRole('link', { name: /Everest Marathon/ })).toHaveCount(0)
  })

  test('browse page shows an empty state when nothing matches', async ({ page }) => {
    await page.goto('/events?q=zzzznothingmatchesthis')

    await expect(page.getByText('No events match your search')).toBeVisible()
  })

  test('event detail shows the schedule, venue and a VAT-inclusive total', async ({ page }) => {
    await page.goto('/events/1')

    await expect(page.getByRole('heading', { name: 'Nepal Tech Summit 2026' })).toBeVisible()
    await expect(page.getByText('Kathmandu Durbar Square Plaza')).toBeVisible()
    await expect(page.getByText('Apex Event Management')).toBeVisible()

    // 1 × 1500 + 13% VAT = 1695
    await expect(page.getByText('1,695', { exact: false })).toBeVisible()

    // Bumping the quantity recalculates: 2 × 1500 + 13% = 3390
    await page.getByRole('button', { name: 'Increase quantity' }).click()
    await expect(page.getByText('3,390', { exact: false })).toBeVisible()
  })

  test('a finished event cannot be booked', async ({ page }) => {
    await page.goto('/events/4')

    await expect(page.getByText('Booking closed')).toBeVisible()
    await expect(page.getByRole('button', { name: 'Book now' })).toHaveCount(0)
  })

  test('signed-out visitors are prompted to sign in before booking', async ({ page }) => {
    await page.goto('/events/1')

    await page.getByRole('button', { name: 'Sign in to book' }).click()
    await expect(page).toHaveURL(/\/login$/)
  })

  test('unknown routes render the 404 page', async ({ page }) => {
    await page.goto('/this-route-does-not-exist')

    await expect(page.getByRole('heading', { name: 'Page not found' })).toBeVisible()
    await expect(page.getByRole('link', { name: 'Go home' })).toBeVisible()
  })

  test('a missing event surfaces the API error rather than a blank page', async ({ page }) => {
    await page.goto('/events/4242')

    await expect(page.getByText('Something went wrong')).toBeVisible()
    await expect(page.getByText(/Event not found with id: 4242/)).toBeVisible()
  })

  test('backend being down shows an actionable message', async ({ page }) => {
    // Kill the connection the way a stopped Spring Boot server would.
    await page.route('**/api/v1/**', (route) => route.abort('connectionrefused'))
    await page.goto('/events')

    await expect(page.getByText(/Cannot reach the server/)).toBeVisible()
  })

  test('the assistant widget answers through the chat endpoint', async ({ page }) => {
    await page.goto('/')

    await page.getByRole('button', { name: 'Open assistant' }).click()
    await page.getByLabel('Message', { exact: true }).fill('How do I find events?')
    await page.getByRole('button', { name: 'Send message' }).click()

    await expect(page.getByText('You can browse events from the Events page.')).toBeVisible()
  })
})
