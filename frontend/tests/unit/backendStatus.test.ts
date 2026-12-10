import { describe, expect, it } from 'vitest'
import { backendStatus } from '../../app/utils/backendStatus'

describe('backendStatus', () => {
  it('is up only for an Actuator body with status UP', () => {
    expect(backendStatus({ status: 'UP' })).toBe('up')
    expect(backendStatus({ groups: ['liveness', 'readiness'], status: 'UP' })).toBe('up')
  })

  it('is down for any other status, an empty response or a malformed body', () => {
    expect(backendStatus({ status: 'DOWN' })).toBe('down')
    expect(backendStatus({ status: 502, title: 'Bad Gateway' })).toBe('down')
    expect(backendStatus(null)).toBe('down')
    expect(backendStatus(undefined)).toBe('down')
    expect(backendStatus('UP')).toBe('down')
  })
})
