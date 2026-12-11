/**
 * The human-readable message of a failed API call: the RFC 9457 ProblemDetail `detail`
 * that the backend (or the proxy's 502) sends, or `fallback` when there is none.
 */
export function problemMessage(error: unknown, fallback = 'Something went wrong. Please try again.'): string {
  if (typeof error === 'object' && error !== null && 'data' in error) {
    const data = (error as { data: unknown }).data
    if (typeof data === 'object' && data !== null && 'detail' in data) {
      const detail = (data as { detail: unknown }).detail
      if (typeof detail === 'string' && detail.trim() !== '') {
        return detail
      }
    }
  }
  return fallback
}
