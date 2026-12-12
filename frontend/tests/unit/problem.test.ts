import { describe, expect, it } from 'vitest'
import { problemMessage, problemStatus } from '../../app/utils/problem'

describe('problemMessage', () => {
  it('returns the ProblemDetail detail of a failed fetch', () => {
    const error = { data: { type: 'about:blank', title: 'Invalid habit name', status: 400, detail: 'Name must not be blank.' } }
    expect(problemMessage(error)).toBe('Name must not be blank.')
  })

  it('returns the proxy message when the API is down', () => {
    expect(problemMessage({ data: { status: 502, detail: 'The API is not reachable.' } })).toBe('The API is not reachable.')
  })

  it('falls back when there is no usable detail', () => {
    expect(problemMessage({ data: { title: 'Bad Request' } }, 'fallback')).toBe('fallback')
    expect(problemMessage({ data: { detail: '  ' } }, 'fallback')).toBe('fallback')
    expect(problemMessage({ data: null }, 'fallback')).toBe('fallback')
    expect(problemMessage(new Error('boom'), 'fallback')).toBe('fallback')
    expect(problemMessage(undefined, 'fallback')).toBe('fallback')
    expect(problemMessage('oops', 'fallback')).toBe('fallback')
  })

  it('has a generic default fallback', () => {
    expect(problemMessage(null)).toMatch(/something went wrong/i)
  })
})

describe('problemStatus', () => {
  it('reads the status of a $fetch error', () => {
    expect(problemStatus({ statusCode: 401, data: { status: 401 } })).toBe(401)
    expect(problemStatus({ status: 409 })).toBe(409)
  })

  it('falls back to the ProblemDetail status in the body', () => {
    expect(problemStatus({ data: { status: 404, detail: 'Habit 1 does not exist.' } })).toBe(404)
  })

  it('is undefined for errors without a status', () => {
    expect(problemStatus(new Error('network'))).toBeUndefined()
    expect(problemStatus(null)).toBeUndefined()
    expect(problemStatus('boom')).toBeUndefined()
  })
})
