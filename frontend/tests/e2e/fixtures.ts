import { test as base, expect, type Locator, type Page } from '@playwright/test'

export const PASSWORD = 'correct horse battery'

/** A unique address per call, so tests never collide in the shared dev database. */
export function uniqueEmail(): string {
  return `e2e-${Date.now().toString(36)}-${Math.random().toString(36).slice(2, 8)}@example.test`
}

interface HabitFixtures {
  /** Sign up a fresh account before the test (default). auth.spec.ts turns this off. */
  signedIn: boolean
  /** The account the test runs as, or null when signedIn is false. */
  account: { email: string } | null
  /** Unique name prefix for this test's habits. */
  habitPrefix: string
  /** Fails the test on page errors, hydration mismatches and Vue warnings. */
  guardConsole: undefined
}

/**
 * Each test signs up its own account through the API, so it starts with an empty habit
 * list and can't see or disturb other tests' data. page.request shares the browser's
 * cookies, so the page is logged in too. (Accounts stay in the dev database; there is
 * no "delete account" yet.)
 */
export const test = base.extend<HabitFixtures>({
  signedIn: [true, { option: true }],

  account: [async ({ page, signedIn }, use) => {
    if (!signedIn) {
      await use(null)
      return
    }
    const email = uniqueEmail()
    const response = await page.request.post('/api/auth/register', { data: { email, password: PASSWORD } })
    expect(response.status(), 'sign-up for the test account').toBe(201)
    await use({ email })
  }, { auto: true }],

  // Playwright reads fixture dependencies from this destructuring, so it must exist even when empty.
  // eslint-disable-next-line no-empty-pattern
  habitPrefix: async ({}, use, testInfo) => {
    await use(`e2e ${testInfo.title.slice(0, 30)} ${Math.random().toString(36).slice(2, 8)}`)
  },

  guardConsole: [async ({ page }, use) => {
    const problems: string[] = []
    page.on('pageerror', error => problems.push(`page error: ${error.message}`))
    page.on('console', (message) => {
      const text = message.text()
      if (text.includes('Hydration') || text.includes('[Vue warn]')) problems.push(`console ${message.type()}: ${text}`)
    })
    await use(undefined)
    expect(problems, 'no page errors, hydration mismatches or Vue warnings').toEqual([])
  }, { auto: true }],
})

export { expect }

/** The row of the habit with exactly this name. */
export function rowFor(page: Page, name: string): Locator {
  return page.getByTestId('habit-row').filter({
    has: page.getByTestId('habit-name').getByText(name, { exact: true }),
  })
}

/** Fills in and submits the login or sign-up form on the current page. */
export async function submitCredentials(page: Page, email: string, password: string) {
  await page.getByLabel('Email').fill(email)
  await page.getByLabel('Password').fill(password)
  await page.getByTestId('auth-form').getByRole('button').click()
}

export async function addHabit(page: Page, name: string) {
  await page.getByLabel('New habit').fill(name)
  await page.getByRole('button', { name: 'Add' }).click()
}

/** Today's and yesterday's toggles, found by aria-current so no test computes dates. */
export async function todayAndYesterday(row: Locator) {
  const toggles = row.getByTestId('day-toggle')
  await expect(toggles).toHaveCount(7)
  const today = toggles.nth(6)
  await expect(today).toHaveAttribute('aria-current', 'date')
  return { today, yesterday: toggles.nth(5) }
}
