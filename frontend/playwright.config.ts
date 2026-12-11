import { defineConfig, devices } from '@playwright/test'

/**
 * End-to-end tests against the running compose stack (web on :3000).
 * Start it first: `docker compose --profile app up -d --wait` (init.sh does this).
 */
export default defineConfig({
  testDir: './tests/e2e',
  // A stray test.only must never shrink the suite unnoticed.
  forbidOnly: true,
  // Flaky tests should show up as failures, not be retried into green.
  retries: 0,
  reporter: [['list'], ['html', { open: 'never' }]],
  use: {
    baseURL: process.env.BASE_URL ?? 'http://localhost:3000',
    trace: 'retain-on-failure',
    screenshot: 'only-on-failure',
  },
  projects: [{ name: 'chromium', use: { ...devices['Desktop Chrome'] } }],
})
