import { toBackendPath } from '../utils/backendPath'

/**
 * Forwards every /api/** request to the Spring API at runtimeConfig.apiBase
 * (env NUXT_API_BASE). proxyRequest passes through the method, headers, query,
 * body and the backend's status code, so the browser never calls the API directly.
 */
export default defineEventHandler(async (event) => {
  const { apiBase } = useRuntimeConfig(event)
  const target = new URL(toBackendPath(event.path), apiBase).toString()

  try {
    return await proxyRequest(event, target)
  }
  catch (error) {
    // The backend is unreachable (refused, DNS, timeout): answer like a gateway
    // instead of crashing the request.
    console.warn(`[api proxy] ${event.method} ${target} failed:`, (error as Error).message)
    setResponseStatus(event, 502)
    setResponseHeader(event, 'content-type', 'application/problem+json')
    return {
      type: 'about:blank',
      title: 'Bad Gateway',
      status: 502,
      detail: 'The API is not reachable.',
    }
  }
})
