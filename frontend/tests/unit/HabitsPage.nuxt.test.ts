import { beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises } from '@vue/test-utils'
import { mountSuspended, registerEndpoint } from '@nuxt/test-utils/runtime'
import { getQuery, readBody, setResponseHeader, setResponseStatus } from 'h3'
import IndexPage from '~/pages/index.vue'
import type { HabitSummary } from '~/types/habit'

// A tiny in-memory stand-in for the API behind the Nuxt proxy.
let stored: HabitSummary[] = []
const requestedTodays: string[] = []
const checked = new Set<string>() // "habitId:day"
let checkInGate: Promise<void> = Promise.resolve()
let failCheckIns = false
let sessionExpired = false

function shiftDay(iso: string, delta: number) {
  const [y, m, d] = iso.split('-').map(Number)
  const date = new Date(Date.UTC(y!, m! - 1, d! + delta))
  return date.toISOString().slice(0, 10)
}

function withStreaks(habit: HabitSummary, today: string): HabitSummary {
  const last7Days = [6, 5, 4, 3, 2, 1, 0].map((back) => {
    const day = shiftDay(today, -back)
    return { day, done: checked.has(`${habit.id}:${day}`) }
  })
  let current = 0
  let day = checked.has(`${habit.id}:${today}`) ? today : shiftDay(today, -1)
  while (checked.has(`${habit.id}:${day}`)) {
    current++
    day = shiftDay(day, -1)
  }
  return { ...habit, currentStreak: current, longestStreak: current, last7Days }
}

registerEndpoint('/api/habits', {
  method: 'GET',
  handler: (event) => {
    const today = String(getQuery(event).today)
    requestedTodays.push(today)
    if (sessionExpired) {
      setResponseStatus(event, 401)
      setResponseHeader(event, 'content-type', 'application/problem+json')
      return { type: 'about:blank', title: 'Not logged in', status: 401, detail: 'Log in to continue.' }
    }
    return stored.map(h => withStreaks(h, today))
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

// Stand-in check-in endpoints for habit 1 on 2026-12-10 (the tests' "today").
for (const method of ['PUT', 'DELETE'] as const) {
  registerEndpoint('/api/habits/1/check-ins/2026-12-10', {
    method,
    handler: async (event) => {
      await checkInGate
      if (failCheckIns) {
        // What the real API sends: an RFC 9457 ProblemDetail body.
        setResponseStatus(event, 500)
        setResponseHeader(event, 'content-type', 'application/problem+json')
        return { type: 'about:blank', title: 'Internal Server Error', status: 500, detail: 'Database unavailable.' }
      }
      if (method === 'PUT') checked.add('1:2026-12-10')
      else checked.delete('1:2026-12-10')
      return null
    },
  })
}

beforeEach(() => {
  checked.clear()
  checkInGate = Promise.resolve()
  failCheckIns = false
  sessionExpired = false
  useState('user').value = { id: 1, email: 'ann@example.test' }
  useState('today').value = '2026-12-10'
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

  it('goes to the login page when the session has expired', async () => {
    sessionExpired = true
    await navigateTo('/')

    await mountSuspended(IndexPage)

    await vi.waitFor(() => expect(useRoute().path).toBe('/login'))
    expect(useState('user').value).toBeNull()
  })

  it('sends today as a YYYY-MM-DD date', async () => {
    await mountSuspended(IndexPage)
    expect(requestedTodays.length).toBeGreaterThan(0)
    expect(requestedTodays.at(-1)).toMatch(/^\d{4}-\d{2}-\d{2}$/)
  })
})

describe('ticking days on the page', () => {
  const readHabit = { id: 1, name: 'Read', createdAt: '2026-12-01T08:00:00Z', currentStreak: 0, longestStreak: 0, last7Days: [] }

  async function mountWithOneHabit() {
    stored = [readHabit]
    const wrapper = await mountSuspended(IndexPage)
    const today = () => wrapper.get('[aria-label="Read, Thu 10 Dec"]')
    const streaks = () => wrapper.get('[data-testid="streaks"]').text()
    return { wrapper, today, streaks }
  }

  it('flips the button before the server answers, then shows the new streak', async () => {
    const { today, streaks } = await mountWithOneHabit()
    let release!: () => void
    checkInGate = new Promise<void>((resolve) => {
      release = resolve
    })
    expect(today().attributes('aria-pressed')).toBe('false')
    expect(streaks()).toBe('Current streak: 0 · Longest: 0')

    await today().trigger('click')
    expect(today().attributes('aria-pressed')).toBe('true') // optimistic, PUT still pending

    release()
    await vi.waitFor(() => expect(streaks()).toBe('Current streak: 1 · Longest: 1'))
    expect(today().attributes('aria-pressed')).toBe('true')
  })

  it('unticks a ticked day', async () => {
    checked.add('1:2026-12-10')
    const { today, streaks } = await mountWithOneHabit()
    expect(today().attributes('aria-pressed')).toBe('true')

    await today().trigger('click')

    await vi.waitFor(() => expect(streaks()).toBe('Current streak: 0 · Longest: 0'))
    expect(today().attributes('aria-pressed')).toBe('false')
  })

  it('rolls the toggle back and shows the error when the call fails', async () => {
    failCheckIns = true
    const { wrapper, today, streaks } = await mountWithOneHabit()

    await today().trigger('click')
    await vi.waitFor(() => expect(wrapper.find('[role="alert"]').exists()).toBe(true))

    expect(today().attributes('aria-pressed')).toBe('false')
    expect(wrapper.get('[role="alert"]').text()).toContain('Database unavailable.')
    expect(streaks()).toBe('Current streak: 0 · Longest: 0')
  })
})
