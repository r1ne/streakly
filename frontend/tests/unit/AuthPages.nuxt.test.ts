import { beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises } from '@vue/test-utils'
import { mountSuspended, registerEndpoint } from '@nuxt/test-utils/runtime'
import { readBody, setResponseHeader, setResponseStatus } from 'h3'
import LoginPage from '~/pages/login.vue'
import SignupPage from '~/pages/signup.vue'
import AccountMenu from '~/components/AccountMenu.vue'

// Stand-ins for the auth API behind the Nuxt proxy.
const accounts = new Map<string, string>() // email -> password
let loggedOut = 0

function problem(event: Parameters<typeof setResponseStatus>[0], status: number, detail: string) {
  setResponseStatus(event, status)
  setResponseHeader(event, 'content-type', 'application/problem+json')
  return { type: 'about:blank', status, detail }
}

registerEndpoint('/api/auth/register', {
  method: 'POST',
  handler: async (event) => {
    const { email, password } = await readBody<{ email: string, password: string }>(event)
    if (accounts.has(email)) return problem(event, 409, 'An account with this email already exists.')
    accounts.set(email, password)
    setResponseStatus(event, 201)
    return { id: accounts.size, email }
  },
})

registerEndpoint('/api/auth/login', {
  method: 'POST',
  handler: async (event) => {
    const { email, password } = await readBody<{ email: string, password: string }>(event)
    if (accounts.get(email) !== password) return problem(event, 401, 'Email or password is incorrect.')
    return { id: 1, email }
  },
})

registerEndpoint('/api/auth/logout', {
  method: 'POST',
  handler: (event) => {
    loggedOut++
    setResponseStatus(event, 204)
    return null
  },
})

async function fillAndSubmit(wrapper: Awaited<ReturnType<typeof mountSuspended>>, email: string, password: string) {
  await wrapper.get('input[type="email"]').setValue(email)
  await wrapper.get('input[type="password"]').setValue(password)
  await wrapper.get('form').trigger('submit')
  await flushPromises()
}

beforeEach(async () => {
  accounts.clear()
  loggedOut = 0
  useState('user').value = null
  await navigateTo('/login')
})

describe('login page', () => {
  it('logs in, remembers the account and goes to the habits page', async () => {
    accounts.set('ann@example.test', 'correct horse')
    const wrapper = await mountSuspended(LoginPage)

    await fillAndSubmit(wrapper, 'ann@example.test', 'correct horse')

    await vi.waitFor(() => expect(useRoute().path).toBe('/'))
    expect(useState('user').value).toEqual({ id: 1, email: 'ann@example.test' })
  })

  it('shows the API message on a wrong password and stays put', async () => {
    accounts.set('ann@example.test', 'correct horse')
    const wrapper = await mountSuspended(LoginPage)

    await fillAndSubmit(wrapper, 'ann@example.test', 'wrong')

    await vi.waitFor(() => expect(wrapper.find('[role="alert"]').exists()).toBe(true))
    expect(wrapper.get('[role="alert"]').text()).toBe('Email or password is incorrect.')
    expect(useState('user').value).toBeNull()
    expect(useRoute().path).toBe('/login')
  })

  it('links to the sign-up page', async () => {
    const wrapper = await mountSuspended(LoginPage)
    expect(wrapper.get('a[href="/signup"]').text()).toBe('Sign up')
  })
})

describe('sign-up page', () => {
  it('creates the account and goes to the habits page', async () => {
    await navigateTo('/signup')
    const wrapper = await mountSuspended(SignupPage)

    await fillAndSubmit(wrapper, 'bob@example.test', 'long enough')

    await vi.waitFor(() => expect(useRoute().path).toBe('/'))
    expect(useState('user').value).toEqual({ id: 1, email: 'bob@example.test' })
  })

  it('shows the API message when the email is taken', async () => {
    accounts.set('bob@example.test', 'x')
    await navigateTo('/signup')
    const wrapper = await mountSuspended(SignupPage)

    await fillAndSubmit(wrapper, 'bob@example.test', 'long enough')

    await vi.waitFor(() => expect(wrapper.find('[role="alert"]').exists()).toBe(true))
    expect(wrapper.get('[role="alert"]').text()).toBe('An account with this email already exists.')
    expect(useState('user').value).toBeNull()
  })
})

describe('account menu', () => {
  it('shows nothing when signed out', async () => {
    const wrapper = await mountSuspended(AccountMenu)
    expect(wrapper.find('[data-testid="account-email"]').exists()).toBe(false)
  })

  it('shows the email and logs out to the login page', async () => {
    useState('user').value = { id: 1, email: 'ann@example.test' }
    await navigateTo('/')
    const wrapper = await mountSuspended(AccountMenu)
    expect(wrapper.get('[data-testid="account-email"]').text()).toBe('ann@example.test')

    await wrapper.get('button').trigger('click')
    await flushPromises()

    expect(loggedOut).toBe(1)
    expect(useState('user').value).toBeNull()
    await vi.waitFor(() => expect(useRoute().path).toBe('/login'))
  })
})
