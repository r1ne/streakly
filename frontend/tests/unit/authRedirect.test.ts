import { describe, expect, it } from 'vitest'
import { authRedirect } from '../../app/utils/authRedirect'

describe('authRedirect', () => {
  it('sends signed-out visitors on private pages to /login', () => {
    expect(authRedirect('/', false)).toBe('/login')
    expect(authRedirect('/anything', false)).toBe('/login')
  })

  it('lets signed-out visitors see the login and sign-up pages', () => {
    expect(authRedirect('/login', false)).toBeNull()
    expect(authRedirect('/signup', false)).toBeNull()
  })

  it('sends signed-in users away from the login and sign-up pages', () => {
    expect(authRedirect('/login', true)).toBe('/')
    expect(authRedirect('/signup', true)).toBe('/')
  })

  it('lets signed-in users through to private pages', () => {
    expect(authRedirect('/', true)).toBeNull()
  })
})
