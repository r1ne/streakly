import { afterEach, beforeEach, describe, expect, it } from 'vitest'
import { toLocalIsoDate } from '../../app/utils/localDate'

// Node re-reads TZ when it changes, so each test can pick its own "browser" time zone.
let originalTz: string | undefined

beforeEach(() => {
  originalTz = process.env.TZ
})

afterEach(() => {
  if (originalTz === undefined) delete process.env.TZ
  else process.env.TZ = originalTz
})

function inZone(tz: string) {
  process.env.TZ = tz
}

describe('toLocalIsoDate', () => {
  it('formats as YYYY-MM-DD with zero padding', () => {
    inZone('UTC')
    expect(toLocalIsoDate(new Date(2026, 0, 5, 12, 0))).toBe('2026-01-05')
  })

  it('changes day exactly at local midnight', () => {
    inZone('Europe/Berlin')
    expect(toLocalIsoDate(new Date(2026, 11, 10, 23, 59, 59, 999))).toBe('2026-12-10')
    expect(toLocalIsoDate(new Date(2026, 11, 11, 0, 0, 0, 0))).toBe('2026-12-11')
  })

  it('uses the local date late in the evening west of UTC, where UTC is already tomorrow', () => {
    inZone('America/Los_Angeles')
    const instant = new Date('2026-12-11T07:30:00Z') // 23:30 on Dec 10 in Los Angeles
    expect(instant.toISOString().slice(0, 10)).toBe('2026-12-11')
    expect(toLocalIsoDate(instant)).toBe('2026-12-10')
  })

  it('uses the local date early in the morning east of UTC, where UTC is still yesterday', () => {
    inZone('Pacific/Kiritimati') // UTC+14
    const instant = new Date('2026-12-10T10:30:00Z') // 00:30 on Dec 11 in Kiritimati
    expect(instant.toISOString().slice(0, 10)).toBe('2026-12-10')
    expect(toLocalIsoDate(instant)).toBe('2026-12-11')
  })

  it('rolls over months and years at local midnight', () => {
    inZone('Asia/Tokyo')
    expect(toLocalIsoDate(new Date(2026, 11, 31, 23, 59, 59))).toBe('2026-12-31')
    expect(toLocalIsoDate(new Date(2027, 0, 1, 0, 0, 0))).toBe('2027-01-01')
    expect(toLocalIsoDate(new Date(2028, 1, 29, 23, 59))).toBe('2028-02-29')
  })

  it('defaults to now', () => {
    inZone('UTC')
    expect(toLocalIsoDate()).toMatch(/^\d{4}-\d{2}-\d{2}$/)
  })
})
