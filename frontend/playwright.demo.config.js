import { defineConfig, devices } from '@playwright/test'

/**
 * Config for the collaborative filtering demonstration.
 *
 * <p>Separate from playwright.config.js on purpose. The main suite mocks every
 * /api/v1 call so it never touches a database; this one does the opposite — it
 * drives a *real* backend so the recommendation engine actually runs. Keeping
 * them apart means the demo can never be mistaken for a hermetic test, and the
 * mocked suite keeps its guarantee of not needing a server.
 *
 * <p>Two projects:
 * <ul>
 *   <li>{@code api} — HTTP straight at the endpoints, no browser.
 *   <li>{@code ui}  — a real browser driving the rating and For-you pages.
 * </ul>
 *
 * <p>Both point at a throwaway backend on 8081 backed by a local Postgres,
 * never the team's Supabase instance. See e2e-demo/README.md.
 */
const API_BASE = process.env.DEMO_API_BASE ?? 'http://localhost:8081'
// 5173, not 4200 — so the demo never fights with a dev server you already have
// open against the real backend. It has to be a port CorsConfig already trusts
// (4200 / 5173 / 127.0.0.1:5173), because the browser sends an Origin header on
// the proxied POSTs and Spring answers 403 for anything else. 5173 is Vite's
// own default and is on that list.
const UI_PORT = Number(process.env.DEMO_UI_PORT ?? 5173)
const UI_BASE = `http://localhost:${UI_PORT}`

export default defineConfig({
  testDir: './e2e-demo',
  // The demo tells a story: build the rating matrix, then read recommendations
  // out of it. Running the steps out of order or concurrently would break it.
  fullyParallel: false,
  workers: 1,
  retries: 0,
  reporter: [['list']],

  projects: [
    {
      name: 'api',
      testMatch: /.*\.api\.spec\.js/,
      use: {
        baseURL: API_BASE,
        extraHTTPHeaders: { 'Content-Type': 'application/json' },
      },
    },
    {
      name: 'ui',
      testMatch: /.*\.ui\.spec\.js/,
      use: {
        ...devices['Desktop Chrome'],
        baseURL: UI_BASE,
        trace: 'retain-on-failure',
        // SLOW_MO makes the run watchable in a headed window during a demo.
        launchOptions: { slowMo: Number(process.env.SLOW_MO ?? 0) },
      },
    },
  ],

  webServer: {
    command: `npm run dev -- --port ${UI_PORT} --strictPort`,
    url: UI_BASE,
    // Repoints the Vite proxy at the demo backend for this server only.
    env: { EC_BACKEND: API_BASE },
    reuseExistingServer: false,
    timeout: 120_000,
  },
})
