const WEEKDAYS = ['Sun', 'Mon', 'Tue', 'Wed', 'Thu', 'Fri', 'Sat'] as const
const MONTHS = ['Jan', 'Feb', 'Mar', 'Apr', 'May', 'Jun', 'Jul', 'Aug', 'Sep', 'Oct', 'Nov', 'Dec'] as const

export interface DayParts {
  weekday: (typeof WEEKDAYS)[number]
  day: number
  month: (typeof MONTHS)[number]
}

/**
 * Weekday, day and month of a YYYY-MM-DD calendar date. The date is built from its parts
 * with the local Date constructor, so no time zone can shift it to a neighbouring day,
 * and fixed English names keep server and browser output identical.
 */
export function dayParts(isoDate: string): DayParts {
  const match = /^(\d{4})-(\d{2})-(\d{2})$/.exec(isoDate)
  if (!match) throw new Error(`Not a YYYY-MM-DD date: ${isoDate}`)
  const [year, month, day] = [Number(match[1]), Number(match[2]), Number(match[3])]
  const date = new Date(year, month - 1, day)
  return { weekday: WEEKDAYS[date.getDay()]!, day, month: MONTHS[month - 1]! }
}

/** Accessible name of a day toggle, e.g. "Read, Tue 8 Dec". */
export function dayLabel(habitName: string, isoDate: string): string {
  const { weekday, day, month } = dayParts(isoDate)
  return `${habitName}, ${weekday} ${day} ${month}`
}
