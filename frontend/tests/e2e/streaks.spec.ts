import { addHabit, expect, rowFor, test, todayAndYesterday } from './fixtures'

test.beforeEach(async ({ page }) => {
  await page.goto('/')
  await expect(page.getByRole('heading', { name: 'Your habits' })).toBeVisible()
})

test('ticking today makes the streak 1 and unticking makes it 0', async ({ page, habitPrefix }) => {
  const name = `${habitPrefix} read`
  await addHabit(page, name)
  const row = rowFor(page, name)
  const streaks = row.getByTestId('streaks')
  const { today } = await todayAndYesterday(row)
  await expect(today).toHaveAttribute('aria-pressed', 'false')
  await expect(streaks).toHaveText('Current streak: 0 · Longest: 0')

  await today.click()
  await expect(today).toHaveAttribute('aria-pressed', 'true')
  await expect(streaks).toHaveText('Current streak: 1 · Longest: 1')

  await today.click()
  await expect(today).toHaveAttribute('aria-pressed', 'false')
  await expect(streaks).toHaveText('Current streak: 0 · Longest: 0')
})

test('ticking yesterday and today makes the streak 2, kept after a reload', async ({ page, habitPrefix }) => {
  const name = `${habitPrefix} run`
  await addHabit(page, name)
  const row = rowFor(page, name)
  const streaks = row.getByTestId('streaks')
  const { today, yesterday } = await todayAndYesterday(row)

  await yesterday.click()
  await expect(streaks).toHaveText('Current streak: 1 · Longest: 1')
  await today.click()
  await expect(streaks).toHaveText('Current streak: 2 · Longest: 2')

  await page.reload()
  const afterReload = await todayAndYesterday(rowFor(page, name))
  await expect(afterReload.yesterday).toHaveAttribute('aria-pressed', 'true')
  await expect(afterReload.today).toHaveAttribute('aria-pressed', 'true')
  await expect(rowFor(page, name).getByTestId('streaks')).toHaveText('Current streak: 2 · Longest: 2')
})
