import { PASSWORD, addHabit, expect, rowFor, submitCredentials, test, uniqueEmail } from './fixtures'

// These tests start signed out and sign up through the UI themselves.
test.use({ signedIn: false })

test('a signed-out visitor is sent to the login page, also by the server render', async ({ page, request }) => {
  const response = await request.get('/', { maxRedirects: 0 })
  expect(response.status()).toBe(302)
  expect(response.headers().location).toBe('/login')

  await page.goto('/')
  await expect(page).toHaveURL(/\/login$/)
  await expect(page.getByRole('heading', { name: 'Log in' })).toBeVisible()
  await expect(page.getByTestId('backend-status')).toHaveText('Backend: up')
})

test('sign up, stay logged in across a reload, log out, log back in', async ({ page, habitPrefix }) => {
  const email = uniqueEmail()
  const habit = `${habitPrefix} read`

  await page.goto('/login')
  await page.getByRole('link', { name: 'Sign up' }).click()
  await expect(page.getByRole('heading', { name: 'Create your account' })).toBeVisible()
  await submitCredentials(page, email, PASSWORD)

  await expect(page).toHaveURL(/\/$/)
  await expect(page.getByTestId('account-email')).toHaveText(email)
  await expect(page.getByTestId('empty-state')).toBeVisible()
  await addHabit(page, habit)
  await expect(rowFor(page, habit)).toBeVisible()

  // The session cookie came through the Nuxt proxy and belongs to the web origin.
  const session = (await page.context().cookies()).find(c => c.name === 'SESSION')
  expect(session).toMatchObject({ httpOnly: true, sameSite: 'Lax', path: '/' })

  await page.reload() // server render with the forwarded cookie
  await expect(page.getByTestId('account-email')).toHaveText(email)
  await expect(rowFor(page, habit)).toBeVisible()

  await page.getByRole('button', { name: 'Log out' }).click()
  await expect(page).toHaveURL(/\/login$/)
  await expect(page.getByTestId('account-email')).toHaveCount(0)
  await page.goto('/')
  await expect(page).toHaveURL(/\/login$/)

  await submitCredentials(page, email.toUpperCase(), PASSWORD)
  await expect(page).toHaveURL(/\/$/)
  await expect(rowFor(page, habit)).toBeVisible()
})

test('a wrong password shows an error and stays on the login page', async ({ page }) => {
  const email = uniqueEmail()
  expect((await page.request.post('/api/auth/register', { data: { email, password: PASSWORD } })).status()).toBe(201)
  await page.request.post('/api/auth/logout')

  await page.goto('/login')
  await submitCredentials(page, email, 'not the password')

  await expect(page.getByRole('alert')).toHaveText('Email or password is incorrect.')
  await expect(page).toHaveURL(/\/login$/)
})

test('signing up with an email that is taken shows an error', async ({ page }) => {
  const email = uniqueEmail()
  expect((await page.request.post('/api/auth/register', { data: { email, password: PASSWORD } })).status()).toBe(201)
  await page.request.post('/api/auth/logout')

  await page.goto('/signup')
  await submitCredentials(page, email, PASSWORD)

  await expect(page.getByRole('alert')).toHaveText('An account with this email already exists.')
  await expect(page).toHaveURL(/\/signup$/)
})

test('a signed-in user skips the login and sign-up pages', async ({ page }) => {
  expect((await page.request.post('/api/auth/register', { data: { email: uniqueEmail(), password: PASSWORD } })).status()).toBe(201)

  await page.goto('/login')
  await expect(page).toHaveURL(/\/$/)
  await page.goto('/signup')
  await expect(page).toHaveURL(/\/$/)
  await expect(page.getByRole('heading', { name: 'Your habits' })).toBeVisible()
})

test("one account never sees another account's habits", async ({ page, browser, habitPrefix }) => {
  const habit = `${habitPrefix} secret`
  expect((await page.request.post('/api/auth/register', { data: { email: uniqueEmail(), password: PASSWORD } })).status()).toBe(201)
  await page.goto('/')
  await addHabit(page, habit)
  await expect(rowFor(page, habit)).toBeVisible()

  const other = await browser.newContext()
  try {
    const otherPage = await other.newPage()
    expect((await otherPage.request.post('/api/auth/register', { data: { email: uniqueEmail(), password: PASSWORD } })).status()).toBe(201)
    await otherPage.goto('/')
    await expect(otherPage.getByTestId('empty-state')).toBeVisible()
    await expect(rowFor(otherPage, habit)).toHaveCount(0)
  }
  finally {
    await other.close()
  }
})
