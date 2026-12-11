/**
 * The calendar date of `date` in the runtime's local time zone, as YYYY-MM-DD.
 * In the browser that is the user's own "today". Never uses toISOString(), which is UTC.
 */
export function toLocalIsoDate(date: Date = new Date()): string {
  const year = String(date.getFullYear()).padStart(4, '0')
  const month = String(date.getMonth() + 1).padStart(2, '0')
  const day = String(date.getDate()).padStart(2, '0')
  return `${year}-${month}-${day}`
}
