/** The logged-in account, as /api/auth/me, /login and /register return it. */
export interface Account {
  id: number
  email: string
}
