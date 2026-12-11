import { addHabit, expect, rowFor, test } from './fixtures'

test.beforeEach(async ({ page }) => {
  await page.goto('/')
  await expect(page.getByRole('heading', { name: 'Your habits' })).toBeVisible()
})

test('adds a habit that is still listed after a reload', async ({ page, habitPrefix }) => {
  const name = `${habitPrefix} read`

  await addHabit(page, name)

  await expect(rowFor(page, name)).toBeVisible()
  await expect(page.getByLabel('New habit')).toHaveValue('')
  await page.reload()
  await expect(rowFor(page, name)).toBeVisible()
})

test('renames a habit with Enter', async ({ page, habitPrefix }) => {
  const name = `${habitPrefix} run`
  const renamed = `${habitPrefix} run 5k`
  await addHabit(page, name)
  await expect(rowFor(page, name)).toBeVisible()

  await page.getByRole('button', { name: `Rename ${name}` }).click()
  const input = page.getByLabel(`Rename ${name}`)
  await expect(input).toBeFocused()
  await input.fill(renamed)
  await input.press('Enter')

  await expect(rowFor(page, renamed)).toBeVisible()
  await expect(rowFor(page, name)).toHaveCount(0)
  await page.reload()
  await expect(rowFor(page, renamed)).toBeVisible()
})

test('deletes a habit after confirming', async ({ page, habitPrefix }) => {
  const name = `${habitPrefix} stretch`
  await addHabit(page, name)
  await expect(rowFor(page, name)).toBeVisible()

  await page.getByRole('button', { name: `Delete ${name}` }).click()
  await expect(rowFor(page, name)).toContainText(`Delete “${name}”?`)
  await page.getByRole('button', { name: 'Yes, delete' }).click()

  await expect(rowFor(page, name)).toHaveCount(0)
  await page.reload()
  await expect(rowFor(page, name)).toHaveCount(0)
})

test('shows a validation error for an empty name', async ({ page }) => {
  const rowsBefore = await page.getByTestId('habit-row').count()

  await page.getByRole('button', { name: 'Add' }).click()

  await expect(page.getByRole('alert')).toHaveText('Name must not be blank.')
  await expect(page.getByLabel('New habit')).toHaveAttribute('aria-invalid', 'true')
  await expect(page.getByTestId('habit-row')).toHaveCount(rowsBefore)
})
