import { defineConfig, devices } from '@playwright/test'

const PORT = 4200
const BASE_URL = `http://localhost:${PORT}`

export default defineConfig({
  testDir: './e2e',
  fullyParallel: true,
  forbidOnly: Boolean(process.env.CI),
  retries: process.env.CI ? 2 : 0,
  workers: process.env.CI ? 1 : undefined,
  reporter: process.env.CI ? [['list'], ['html', { open: 'never' }]] : 'list',

  use: {
    baseURL: BASE_URL,
    trace: 'on-first-retry',
    screenshot: 'only-on-failure',
    // `npm run test:watch` sets SLOW_MO so the run is watchable in a real
    // window; unset (the default) it runs at full speed.
    launchOptions: { slowMo: Number(process.env.SLOW_MO ?? 0) },
  },

  projects: [{ name: 'chromium', use: { ...devices['Desktop Chrome'] } }],

  // Reuses an already-running dev server so a test run never fights with the
  // one you have open; starts its own if nothing is listening.
  webServer: {
    command: 'npm run dev',
    url: BASE_URL,
    reuseExistingServer: !process.env.CI,
    timeout: 120_000,
  },
})
