import { describe, expect, it } from 'vitest'
import { toBackendPath } from '../../server/utils/backendPath'

describe('toBackendPath', () => {
  it('maps /api/health to the actuator health endpoint', () => {
    expect(toBackendPath('/api/health')).toBe('/actuator/health')
    expect(toBackendPath('/api/health/')).toBe('/actuator/health')
  })

  it('forwards other /api paths unchanged', () => {
    expect(toBackendPath('/api/habits')).toBe('/api/habits')
    expect(toBackendPath('/api/habits/3/check-ins/2026-12-10')).toBe('/api/habits/3/check-ins/2026-12-10')
  })

  it('keeps the query string', () => {
    expect(toBackendPath('/api/habits?today=2026-12-10')).toBe('/api/habits?today=2026-12-10')
    expect(toBackendPath('/api/health?verbose=1')).toBe('/actuator/health?verbose=1')
  })

  it('does not treat paths that merely start with "health" as the alias', () => {
    expect(toBackendPath('/api/healthy-habits')).toBe('/api/healthy-habits')
  })
})
