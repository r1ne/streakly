import { beforeEach, describe, expect, it } from 'vitest'
import { mountSuspended, registerEndpoint } from '@nuxt/test-utils/runtime'
import { createError } from 'h3'
import BackendStatus from '~/components/BackendStatus.vue'

// One endpoint whose answer each test chooses; re-registering the same route is avoided.
let respond: () => unknown = () => ({ status: 'UP' })
registerEndpoint('/api/health', () => respond())

describe('BackendStatus', () => {
  beforeEach(() => {
    clearNuxtData('backend-health')
  })

  it('shows "Backend: up" when the API reports UP', async () => {
    respond = () => ({ groups: ['liveness', 'readiness'], status: 'UP' })
    const wrapper = await mountSuspended(BackendStatus)
    expect(wrapper.get('[data-testid="backend-status"]').text()).toBe('Backend: up')
  })

  it('shows "Backend: down" when the API reports DOWN', async () => {
    respond = () => ({ status: 'DOWN' })
    const wrapper = await mountSuspended(BackendStatus)
    expect(wrapper.get('[data-testid="backend-status"]').text()).toBe('Backend: down')
  })

  it('shows "Backend: down" instead of crashing when the proxy answers 502', async () => {
    respond = () => {
      throw createError({ statusCode: 502, statusMessage: 'Bad Gateway' })
    }
    const wrapper = await mountSuspended(BackendStatus)
    expect(wrapper.get('[data-testid="backend-status"]').text()).toBe('Backend: down')
  })
})
