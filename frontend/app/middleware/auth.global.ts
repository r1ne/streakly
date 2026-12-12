/**
 * Signed-out visitors only see /login and /signup; signed-in ones skip those two.
 * Runs during SSR first (so a signed-out visitor gets a redirect, not a flash of the
 * habits page) and then on every client-side navigation.
 */
export default defineNuxtRouteMiddleware(async (to) => {
  const { user, loaded, fetchUser } = useAuth()
  if (!loaded.value) await fetchUser()

  const target = authRedirect(to.path, user.value !== null)
  if (target) return navigateTo(target)
})
