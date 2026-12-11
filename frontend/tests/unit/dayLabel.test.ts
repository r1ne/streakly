import { afterEach, beforeEach, describe, expect, it } from 'vitest'
import { dayLabel, dayParts } from '../../app/utils/dayLabel'

let originalTz: string | undefined
beforeEach(() => {
  originalTz = process.env.TZ
})
afterEach(() => {
  if (originalTz === undefined) delete process.env.TZ
  else process.env.TZ = originalTz
})

describe('dayParts / dayLabel', () => {
  it('labels a day like "Read, Tue 8 Dec"', () => {
    expect(dayLabel('Read', '2026-12-08')).toBe('Read, Tue 8 Dec')
    expect(dayParts('2026-12-08')).toEqual({ weekday: 'Tue', day: 8, month: 'Dec' })
  })

  it('crosses month and year boundaries', () => {
    expect(dayLabel('Run', '2026-11-30')).toBe('Run, Mon 30 Nov')
    expect(dayLabel('Run', '2026-12-31')).toBe('Run, Thu 31 Dec')
    expect(dayLabel('Run', '2027-01-01')).toBe('Run, Fri 1 Jan')
  })

  it('handles a leap day', () => {
    expect(dayLabel('Run', '2028-02-29')).toBe('Run, Tue 29 Feb')
  })

  it.each(['UTC', 'America/Los_Angeles', 'Pacific/Kiritimati', 'Asia/Yerevan'])(
    'gives the same weekday in %s (no time-zone shift)',
    (tz) => {
      process.env.TZ = tz
      expect(dayParts('2026-12-08').weekday).toBe('Tue')
      expect(dayParts('2027-01-01').weekday).toBe('Fri')
    },
  )

  it('rejects anything that is not YYYY-MM-DD', () => {
    expect(() => dayParts('8 Dec 2026')).toThrow()
    expect(() => dayParts('2026-12-08T00:00:00Z')).toThrow()
  })
})
