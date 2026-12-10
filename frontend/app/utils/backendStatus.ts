export type BackendStatus = 'up' | 'down'

/** Reads a Spring Actuator health body. Anything other than `status: "UP"` counts as down. */
export function backendStatus(health: unknown): BackendStatus {
  if (health && typeof health === 'object' && (health as { status?: unknown }).status === 'UP') {
    return 'up'
  }
  return 'down'
}
