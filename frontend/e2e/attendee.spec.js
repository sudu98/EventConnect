import { test, expect, db, signIn } from './fixtures/api'

test.beforeEach(async ({ page }) => {
  await signIn(page, 'attendee')
})

test.describe('Booking journey', () => {
  test('booking an event creates a booking and lands on checkout', async ({ page }) => {
    let createdWith = null
    page.on('request', (req) => {
      if (req.method() === 'POST' && req.url().endsWith('/bookings')) {
        createdWith = req.postDataJSON()
      }
    })

    await page.goto('/events/1')
    await page.getByRole('button', { name: 'Increase quantity' }).click()
    await page.getByRole('button', { name: 'Book now' }).click()

    await expect(page).toHaveURL(/\/checkout\/500$/)

    // The attendee id must be the AttendeeProfile id, not the user id.
    expect(createdWith).toEqual({
      eventId: 1,
      attendeeId: db.ATTENDEE_PROFILE.attendeeProfileId,
      quantity: 2,
      currency: 'NPR',
    })
  })

  test('checkout shows the server-calculated totals', async ({ page }) => {
    await page.goto('/checkout/500')

    await expect(page.getByRole('heading', { name: 'Checkout' })).toBeVisible()
    await expect(page.getByText('BK-PENDING-500')).toBeVisible()
    await expect(page.getByText('Nepal Tech Summit 2026')).toBeVisible()
    await expect(page.getByText('3,390', { exact: false }).first()).toBeVisible()
  })

  test('paying redirects to the eSewa deeplink and remembers the transaction', async ({ page }) => {
    await page.goto('/checkout/500')

    // Catch the outbound hop instead of actually leaving for eSewa.
    await page.route('https://rc-links.esewa.com.np/**', (route) =>
      route.fulfill({ status: 200, contentType: 'text/html', body: '<h1>eSewa sandbox</h1>' }),
    )

    // Named by gateway — checkout offers Khalti alongside eSewa, so a bare
    // /^Pay/ now matches both buttons.
    await page.getByRole('button', { name: /with eSewa$/ }).click()

    await expect(page).toHaveURL('https://rc-links.esewa.com.np/pay/VkQ=')
  })

  test('an already-paid booking cannot be paid again', async ({ page }) => {
    await page.goto('/checkout/501')

    await expect(page.getByText('This booking is already paid.')).toBeVisible()
    await expect(page.getByRole('button', { name: /^Pay/ })).toHaveCount(0)
  })

  test('cancelling from checkout returns to my bookings', async ({ page }) => {
    await page.goto('/checkout/500')

    await page.getByRole('button', { name: 'Cancel this booking' }).click()
    await expect(page.getByRole('dialog')).toBeVisible()
    await page.getByRole('button', { name: 'Yes, cancel it' }).click()

    await expect(page).toHaveURL(/\/my\/bookings$/)
  })
})

test.describe('Payment result', () => {
  test('a successful payment confirms the booking and offers the ticket', async ({ page }) => {
    await page.goto('/payment/result?booking_id=VkQ%3D')

    await expect(page.getByRole('heading', { name: 'Payment successful' })).toBeVisible()
    await expect(page.getByText('000DTSM')).toBeVisible()
    await expect(page.getByRole('link', { name: 'View my ticket' })).toBeVisible()
  })

  test('a failed payment tells the user no money was taken', async ({ page }) => {
    await page.route('**/api/v1/payments/esewa/status/**', (route) =>
      route.fulfill({
        status: 200,
        contentType: 'application/json',
        body: JSON.stringify(db.ok({ ...db.PAYMENT_INITIATED, paymentStatus: 'FAILED' })),
      }),
    )

    await page.goto('/payment/result?booking_id=VkQ%3D')

    await expect(page.getByRole('heading', { name: 'Payment did not go through' })).toBeVisible()
    await expect(page.getByText(/No money has been taken/)).toBeVisible()
  })

  test('landing with no transaction reference does not spin forever', async ({ page }) => {
    await page.goto('/payment/result')

    await expect(page.getByRole('heading', { name: 'Still processing' })).toBeVisible()
  })
})

test.describe('My bookings', () => {
  test('shows only this attendee\'s bookings', async ({ page }) => {
    await page.goto('/my/bookings')

    await expect(page.getByText('BK-PENDING-500')).toBeVisible()
    await expect(page.getByText('BK-CONFIRMED-501')).toBeVisible()

    // GET /bookings returns every booking on the platform; the page must not
    // leak another attendee's row.
    await expect(page.getByText('BK-SOMEONE-ELSE-502')).toHaveCount(0)
  })

  test('tabs filter by booking state', async ({ page }) => {
    await page.goto('/my/bookings')

    await page.getByRole('button', { name: 'Confirmed' }).click()
    await expect(page.getByText('BK-CONFIRMED-501')).toBeVisible()
    await expect(page.getByText('BK-PENDING-500')).toHaveCount(0)

    await page.getByRole('button', { name: 'Awaiting payment' }).click()
    await expect(page.getByText('BK-PENDING-500')).toBeVisible()
    await expect(page.getByText('BK-CONFIRMED-501')).toHaveCount(0)
  })

  test('an unpaid booking offers Pay now, a paid one offers tickets', async ({ page }) => {
    await page.goto('/my/bookings')

    await expect(page.getByRole('link', { name: 'Pay now' })).toHaveAttribute(
      'href',
      '/checkout/500',
    )
    await expect(page.getByRole('link', { name: 'View tickets' })).toHaveAttribute(
      'href',
      '/my/tickets',
    )
  })
})

test.describe('My tickets', () => {
  test('renders a scannable QR code for each issued ticket', async ({ page }) => {
    await page.goto('/my/tickets')

    await expect(page.getByRole('heading', { name: 'My tickets' })).toBeVisible()
    await expect(page.getByText('TKT-2026-0001').first()).toBeVisible()

    // The QR is generated client-side from the ticket number.
    const qr = page.getByRole('img', { name: 'QR code for ticket TKT-2026-0001' }).first()
    await expect(qr).toBeVisible()
    await expect(qr).toHaveAttribute('src', /^data:image\/png;base64,/)
  })

  test('opening a ticket shows the enlarged code and event details', async ({ page }) => {
    await page.goto('/my/tickets')

    await page.getByRole('button', { name: 'Enlarge QR code' }).first().click()

    const dialog = page.getByRole('dialog')
    await expect(dialog).toBeVisible()
    // Appears twice — as the dialog subtitle and under the enlarged code.
    await expect(dialog.getByText('TKT-2026-0001').first()).toBeVisible()
    await expect(dialog.getByText('Pokhara Lakeside Amphitheatre')).toBeVisible()
  })
})

test.describe('Attendee onboarding', () => {
  test('an attendee with no profile is pushed to profile setup before booking', async ({ page }) => {
    // No AttendeeProfile exists for this user yet.
    await page.route('**/api/v1/attendee-profiles?**', (route) =>
      route.fulfill({
        status: 200,
        contentType: 'application/json',
        body: JSON.stringify(db.ok(db.page([]))),
      }),
    )

    await page.goto('/events/1')
    await page.getByRole('button', { name: 'Book now' }).click()

    await expect(page).toHaveURL(/\/my\/profile\/setup$/)
    await expect(page.getByRole('heading', { name: 'Complete your profile' })).toBeVisible()
  })

  test('the profile page shows the attendee details', async ({ page }) => {
    await page.goto('/my/profile')

    await expect(page.getByRole('heading', { name: 'Asha Gurung' })).toBeVisible()
    await expect(page.getByText('Balkumari, Lalitpur')).toBeVisible()
    await expect(page.getByText('9812345678')).toBeVisible()
  })
})

test.describe('Notifications', () => {
  test('the bell shows the unread count and lists notifications', async ({ page }) => {
    await page.goto('/my/bookings')

    const bell = page.getByRole('button', { name: 'Notifications, 1 unread' })
    await expect(bell).toBeVisible()

    await bell.click()
    await expect(page.getByText('Booking confirmed')).toBeVisible()
    await expect(page.getByText(/Your ticket for Himalayan Acoustic/)).toBeVisible()
  })
})
