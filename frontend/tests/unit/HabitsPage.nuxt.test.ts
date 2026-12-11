import { beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises } from '@vue/test-utils'
import { mountSuspended, registerEndpoint } from '@nuxt/test-utils/runtime'
import { getQuery, readBody } from 'h3'
import IndexPage from '~/pages/index.vue'
import type { HabitSummary } from '~/types/habit'

// A tiny in-memory stand-in for the API behind the Nuxt proxy.
let stored: HabitSummary[] = []
const requestedTodays: string[] = []

registerEndpoint('/api/habits', {
  method: 'GET',
  handler: (event) => {
    requestedTodays.push(String(getQuery(event).today))
    return stored
  },
})

registerEndpoint('/api/habits', {
  method: 'POST',
  handler: async (event) => {
    const { name } = await readBody<{ name: string }>(event)
    const habit = {
      id: stored.length + 1,
      name: name.trim(),
      createdAt: '2026-12-10T08:00:00Z',
      currentStreak: 0,
      longestStreak: 0,
      last7Days: [],
    }
    stored = [...stored, habit]
    return { id: habit.id, name: habit.name, createdAt: habit.createdAt }
  },
})

beforeEach(() => {
  stored = []
  requestedTodays.length = 0
  clearNuxtData('habits')
})

describe('habits page', () => {
  it('shows the empty state when there are no habits', async () => {
    const wrapper = await mountSuspended(IndexPage)

    expect(wrapper.get('[data-testid="empty-state"]').text()).toBe('No habits yet. Add your first one above.')
    expect(wrapper.findAll('[data-testid="habit-row"]')).toHaveLength(0)
  })

  it('lists existing habits', async () => {
    stored = [
      { id: 1, name: 'Read', createdAt: '2026-12-01T08:00:00Z', currentStreak: 0, longestStreak: 0, last7Days: [] },
      { id: 2, name: 'Run', createdAt: '2026-12-02T08:00:00Z', currentStreak: 0, longestStreak: 0, last7Days: [] },
    ]
    const wrapper = await mountSuspended(IndexPage)

    expect(wrapper.findAll('[data-testid="habit-name"]').map(n => n.text())).toEqual(['Read', 'Run'])
    expect(wrapper.find('[data-testid="empty-state"]').exists()).toBe(false)
  })

  it('shows a new habit after adding it, in the same page without a reload', async () => {
    const wrapper = await mountSuspended(IndexPage)
    const pageRoot = wrapper.element

    await wrapper.get('#new-habit-name').setValue('  Read  ')
    await wrapper.get('[data-testid="add-habit-form"]').trigger('submit')
    await flushPromises()
    await vi.waitFor(() => expect(wrapper.findAll('[data-testid="habit-row"]')).toHaveLength(1))

    expect(wrapper.get('[data-testid="habit-name"]').text()).toBe('Read')
    expect(wrapper.find('[data-testid="empty-state"]').exists()).toBe(false)
    expect(wrapper.element).toBe(pageRoot) // same mounted page, nothing reloaded
  })

  it('sends today as a YYYY-MM-DD date', async () => {
    await mountSuspended(IndexPage)
    expect(requestedTodays.length).toBeGreaterThan(0)
    expect(requestedTodays.at(-1)).toMatch(/^\d{4}-\d{2}-\d{2}$/)
  })
})
