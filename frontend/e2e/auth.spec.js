import { test, expect, db, signIn } from './fixtures/api'

test.describe('Authentication', () => {
  test('signing in as an attendee lands on my bookings', async ({ page }) => {
    await page.goto('/login')

    await page.getByLabel('Email').fill('attendee@test.com')
    await page.getByLabel('Password').fill('Password123!')
    await page.getByRole('button', { name: 'Sign in' }).click()

    await expect(page).toHaveURL(/\/my\/bookings$/)
    await expect(page.getByRole('heading', { name: 'My bookings' })).toBeVisible()
  })

  test('signing in as an organizer lands on the organizer console', async ({ page }) => {
    await page.goto('/login')

    await page.getByLabel('Email').fill('organizer@test.com')
    await page.getByLabel('Password').fill('Password123!')
    await page.getByRole('button', { name: 'Sign in' }).click()

    await expect(page).toHaveURL(/\/organizer$/)
    await expect(page.getByRole('navigation').getByText('Organizer console')).toBeVisible()
  })

  test('signing in as an admin lands on the admin console', async ({ page }) => {
    await page.goto('/login')

    await page.getByLabel('Email').fill('admin@test.com')
    await page.getByLabel('Password').fill('Password123!')
    await page.getByRole('button', { name: 'Sign in' }).click()

    await expect(page).toHaveURL(/\/admin$/)
    await expect(page.getByRole('heading', { name: 'Platform overview' })).toBeVisible()
  })

  test('bad credentials show the server message and keep the user signed out', async ({ page }) => {
    await page.goto('/login')

    await page.getByLabel('Email').fill('attendee@test.com')
    await page.getByLabel('Password').fill('WrongPassword1!')
    await page.getByRole('button', { name: 'Sign in' }).click()

    await expect(page.getByRole('alert')).toContainText('Invalid email or password')
    await expect(page).toHaveURL(/\/login$/)
  })

  test('registration rejects a weak password before hitting the API', async ({ page }) => {
    let registerCalled = false
    page.on('request', (req) => {
      if (req.url().includes('/auth/register')) registerCalled = true
    })

    await page.goto('/register')
    await page.getByLabel('First name').fill('Test')
    await page.getByLabel('Last name').fill('User')
    await page.getByLabel('Email').fill('new@test.com')
    await page.getByLabel('Password').fill('weak')
    await page.getByRole('button', { name: 'Create account' }).click()

    await expect(page.getByText(/At least 8 characters/).first()).toBeVisible()
    expect(registerCalled).toBe(false)
  })

  test('the account type toggle switches between attendee and organizer', async ({ page }) => {
    await page.goto('/register')

    const attendee = page.getByRole('button', { name: /Attendee/ })
    const organizer = page.getByRole('button', { name: /Organizer/ })

    await expect(attendee).toHaveAttribute('aria-pressed', 'true')
    await organizer.click()
    await expect(organizer).toHaveAttribute('aria-pressed', 'true')
    await expect(attendee).toHaveAttribute('aria-pressed', 'false')
  })

  test('signing out clears the session and returns to the public site', async ({ page }) => {
    // Signs in through the form rather than seeding storage: sign-out does a
    // hard reload, and an addInitScript-seeded token would simply come back.
    await page.goto('/login')
    await page.getByLabel('Email').fill('attendee@test.com')
    await page.getByLabel('Password').fill('Password123!')
    await page.getByRole('button', { name: 'Sign in' }).click()
    await expect(page).toHaveURL(/\/my\/bookings$/)

    await page.locator('header button[aria-haspopup="menu"]').click()
    await page.getByRole('menuitem', { name: 'Sign out' }).click()

    await expect(page).toHaveURL(/localhost:4200\/$/)
    // Scoped to the header — the footer has a "Sign in" link too.
    await expect(page.getByRole('banner').getByRole('link', { name: 'Sign in' })).toBeVisible()

    const storage = await page.evaluate(() => ({
      token: localStorage.getItem('ec.token'),
      session: localStorage.getItem('ec.session'),
    }))
    expect(storage.token).toBeNull()
    expect(storage.session).toBeNull()
  })
})

test.describe('Route guards', () => {
  test('signed-out users are redirected to login and returned after signing in', async ({ page }) => {
    await page.goto('/my/tickets')
    await expect(page).toHaveURL(/\/login$/)

    await page.getByLabel('Email').fill('attendee@test.com')
    await page.getByLabel('Password').fill('Password123!')
    await page.getByRole('button', { name: 'Sign in' }).click()

    // Bounced back to the page that was originally requested.
    await expect(page).toHaveURL(/\/my\/tickets$/)
  })

  test('an attendee cannot reach the admin console', async ({ page }) => {
    await signIn(page, 'attendee')
    await page.goto('/admin/users')

    await expect(page).toHaveURL(/\/my\/bookings$/)
  })

  test('an attendee cannot reach the organizer console', async ({ page }) => {
    await signIn(page, 'attendee')
    await page.goto('/organizer/events')

    await expect(page).toHaveURL(/\/my\/bookings$/)
  })

  test('an organizer cannot reach the admin console', async ({ page }) => {
    await signIn(page, 'organizer')
    await page.goto('/admin')

    await expect(page).toHaveURL(/\/organizer$/)
  })

  test('an expired session is treated as signed out', async ({ page }) => {
    await page.addInitScript(() => {
      localStorage.setItem('ec.token', 'stale.jwt')
      localStorage.setItem(
        'ec.session',
        JSON.stringify({
          userId: 10,
          email: 'attendee@test.com',
          role: 'ATTENDEE',
          expiresAt: Date.now() - 1000,
        }),
      )
    })

    await page.goto('/my/bookings')
    await expect(page).toHaveURL(/\/login$/)
  })

  test('a 401 from the API signs the user out mid-session', async ({ page }) => {
    await signIn(page, 'attendee')

    // The token is rejected the moment the page tries to use it.
    await page.route('**/api/v1/bookings**', (route) =>
      route.fulfill({
        status: 401,
        contentType: 'application/json',
        body: JSON.stringify(db.fail(401, 'JWT expired')),
      }),
    )

    await page.goto('/my/bookings')

    await expect(page).toHaveURL(/\/login$/)
    const token = await page.evaluate(() => localStorage.getItem('ec.token'))
    expect(token).toBeNull()
  })
})
