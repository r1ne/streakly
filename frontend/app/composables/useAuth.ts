import type { Account } from '~/types/account'

/**
 * The logged-in account and the actions that change it. The session itself is the
 * HttpOnly SESSION cookie set by the API; the page never sees it. `loaded` tells the
 * middleware whether /api/auth/me has been asked yet (once per page load, during SSR).
 */
export function useAuth() {
  const user = useState<Account | null>('user', () => null)
  const loaded = useState('user-loaded', () => false)

  /** Asks the API who is logged in. During SSR the browser's cookie is forwarded. */
  async function fetchUser() {
    const requestFetch = useRequestFetch()
    try {
      user.value = await requestFetch<Account>('/api/auth/me')
    }
    catch {
      user.value = null // 401, or the API is down: treat as signed out
    }
    loaded.value = true
  }

  async function signedIn(account: Account) {
    user.value = account
    loaded.value = true
    clearNuxtData('habits') // never show the previous account's list
    await navigateTo('/')
  }

  async function signUp(email: string, password: string) {
    await signedIn(await $fetch<Account>('/api/auth/register', { method: 'POST', body: { email, password } }))
  }

  async function logIn(email: string, password: string) {
    await signedIn(await $fetch<Account>('/api/auth/login', { method: 'POST', body: { email, password } }))
  }

  async function signedOut() {
    user.value = null
    loaded.value = true
    clearNuxtData('habits')
    await navigateTo('/login')
  }

  async function logOut() {
    await $fetch('/api/auth/logout', { method: 'POST' })
    await signedOut()
  }

  /** A 401 means the session expired or was ended elsewhere: go to the login page. */
  async function handleUnauthorized(error: unknown): Promise<boolean> {
    if (problemStatus(error) !== 401) return false
    await signedOut()
    return true
  }

  return { user, loaded, fetchUser, signUp, logIn, logOut, handleUnauthorized }
}
