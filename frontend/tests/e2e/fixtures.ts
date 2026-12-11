import { test as base, expect, type Locator, type Page } from '@playwright/test'

interface HabitFixtures {
  /** Unique name prefix for this test; habits starting with it are deleted afterwards. */
  habitPrefix: string
  /** Fails the test on page errors, hydration mismatches and Vue warnings. */
  guardConsole: undefined
}

/**
 * The suite shares the local dev database, so tests never assume an empty list:
 * each one works only with habits named after its own unique prefix and removes them
 * when it finishes.
 */
export const test = base.extend<HabitFixtures>({
  habitPrefix: async ({ request }, use, testInfo) => {
    const prefix = `e2e ${testInfo.title.slice(0, 30)} ${Math.random().toString(36).slice(2, 8)}`
    await use(prefix)
    const list = await request.get('/api/habits', { params: { today: '2000-01-01' } })
    const habits = (await list.json()) as { id: number, name: string }[]
    for (const habit of habits.filter(h => h.name.startsWith(prefix))) {
      await request.delete(`/api/habits/${habit.id}`)
    }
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
