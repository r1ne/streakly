/** Pages a signed-out visitor may see. Everything else needs an account. */
export const PUBLIC_PAGES = ['/login', '/signup']

/**
 * Where the auth middleware sends a visitor, or null to let them through:
 * signed out on a private page goes to /login; signed in on /login or /signup goes home.
 */
export function authRedirect(path: string, signedIn: boolean): string | null {
  const isPublic = PUBLIC_PAGES.includes(path)
  if (!signedIn && !isPublic) return '/login'
  if (signedIn && isPublic) return '/'
  return null
}
