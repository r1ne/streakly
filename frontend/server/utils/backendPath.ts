/**
 * Maps a Nuxt `/api/**` request path (with its query string) to the backend path.
 *
 * `/api/health` is the one alias: it maps to Spring's `/actuator/health`.
 * Every other path is forwarded unchanged, so `/api/habits?today=...` reaches the
 * backend as `/api/habits?today=...`.
 */
export function toBackendPath(requestPath: string): string {
  const queryStart = requestPath.indexOf('?')
  const path = queryStart === -1 ? requestPath : requestPath.slice(0, queryStart)
  const query = queryStart === -1 ? '' : requestPath.slice(queryStart)

  if (path === '/api/health' || path === '/api/health/') {
    return `/actuator/health${query}`
  }
  return `${path}${query}`
}
