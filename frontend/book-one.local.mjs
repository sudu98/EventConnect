import { chromium } from '@playwright/test'

const APP = 'http://localhost:4200'
const EVENT_ID = process.env.EVENT_ID

const browser = await chromium.launch({ headless: !process.env.HEADED, slowMo: Number(process.env.SLOW_MO ?? 0) })
const page = await browser.newPage({ viewport: { width: 1440, height: 1000 } })

await page.goto(`${APP}/login`)
await page.getByLabel('Email').fill(process.env.EMAIL)
await page.getByLabel('Password').fill(process.env.PASSWORD)
await page.getByRole('button', { name: 'Sign in' }).click()
await page.waitForURL((u) => !u.pathname.includes('/login'), { timeout: 30000 })

await page.goto(`${APP}/events/${EVENT_ID}`)
await page.getByRole('button', { name: 'Book now' }).waitFor({ timeout: 30000 })
await page.getByRole('button', { name: 'Book now' }).click()
await page.waitForURL(/\/checkout\/\d+/, { timeout: 45000 })
const bookingId = page.url().match(/\/checkout\/(\d+)/)[1]
console.log(`BOOKING_ID=${bookingId}  EVENT_ID=${EVENT_ID}`)
await browser.close()
