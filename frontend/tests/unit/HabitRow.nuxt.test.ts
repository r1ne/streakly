import { afterEach, describe, expect, it, vi } from 'vitest'
import { flushPromises } from '@vue/test-utils'
import { mountSuspended } from '@nuxt/test-utils/runtime'
import HabitRow from '~/components/HabitRow.vue'

const days = ['2026-12-04', '2026-12-05', '2026-12-06', '2026-12-07', '2026-12-08', '2026-12-09', '2026-12-10']
const habit = {
  id: 7,
  name: 'Read',
  createdAt: '2026-12-01T08:00:00Z',
  currentStreak: 2,
  longestStreak: 5,
  last7Days: days.map(day => ({ day, done: day === '2026-12-08' || day === '2026-12-09' })),
}

interface RowActions {
  rename: (id: number, name: string) => Promise<void>
  remove: (id: number) => Promise<void>
  toggleDay: (id: number, day: string, done: boolean) => Promise<void>
}

async function mountRow(overrides: Partial<RowActions> = {}) {
  const rename = vi.fn().mockResolvedValue(undefined)
  const remove = vi.fn().mockResolvedValue(undefined)
  const toggleDay = vi.fn().mockResolvedValue(undefined)
  const props: RowActions & { habit: typeof habit } = { habit, rename, remove, toggleDay, ...overrides }
  const wrapper = await mountSuspended(HabitRow, { props })
  return { wrapper, rename: props.rename, remove: props.remove, toggleDay: props.toggleDay }
}

function button(wrapper: Awaited<ReturnType<typeof mountRow>>['wrapper'], text: string) {
  const found = wrapper.findAll('button').find(b => b.text() === text)
  if (!found) throw new Error(`no button "${text}"`)
  return found
}

afterEach(() => {
  vi.restoreAllMocks()
  vi.unstubAllGlobals()
})

describe('HabitRow rename', () => {
  it('saves on Enter', async () => {
    const { wrapper, rename } = await mountRow()

    await button(wrapper, 'Rename').trigger('click')
    const input = wrapper.get('input')
    expect((input.element as HTMLInputElement).value).toBe('Read')
    await input.setValue('Read 20 pages')
    await input.trigger('keydown', { key: 'Enter' })
    await flushPromises()

    expect(rename).toHaveBeenCalledWith(7, 'Read 20 pages')
    expect(wrapper.find('input').exists()).toBe(false)
  })

  it('cancels on Escape without saving', async () => {
    const { wrapper, rename } = await mountRow()

    await button(wrapper, 'Rename').trigger('click')
    await wrapper.get('input').setValue('Something else')
    await wrapper.get('input').trigger('keydown', { key: 'Escape' })
    await flushPromises()

    expect(rename).not.toHaveBeenCalled()
    expect(wrapper.find('input').exists()).toBe(false)
    expect(wrapper.get('[data-testid="habit-name"]').text()).toBe('Read')
  })

  it('stays in edit mode and shows the API message when the rename is rejected', async () => {
    const rename = vi.fn().mockRejectedValue({ data: { detail: 'Name must be at most 60 characters.' } })
    const { wrapper } = await mountRow({ rename })

    await button(wrapper, 'Rename').trigger('click')
    await wrapper.get('input').setValue('x'.repeat(61))
    await wrapper.get('input').trigger('keydown', { key: 'Enter' })
    await flushPromises()

    expect(wrapper.find('input').exists()).toBe(true)
    expect(wrapper.get('[role="alert"]').text()).toBe('Name must be at most 60 characters.')
  })
})

describe('HabitRow delete', () => {
  it('asks for confirmation inside the page before deleting', async () => {
    const confirmSpy = vi.fn(() => true)
    vi.stubGlobal('confirm', confirmSpy) // happy-dom has none; any call would show up here
    const { wrapper, remove } = await mountRow()

    await button(wrapper, 'Delete').trigger('click')

    expect(remove).not.toHaveBeenCalled()
    expect(wrapper.text()).toContain('Delete “Read”?')

    await button(wrapper, 'Yes, delete').trigger('click')
    await flushPromises()

    expect(remove).toHaveBeenCalledWith(7)
    expect(confirmSpy).not.toHaveBeenCalled()
  })

  it('does nothing when the confirmation is cancelled', async () => {
    const { wrapper, remove } = await mountRow()

    await button(wrapper, 'Delete').trigger('click')
    await button(wrapper, 'Cancel').trigger('click')

    expect(remove).not.toHaveBeenCalled()
    expect(wrapper.text()).not.toContain('Delete “Read”?')
    expect(button(wrapper, 'Rename').exists()).toBe(true)
  })
})

describe('HabitRow weekly grid', () => {
  it('shows the last 7 days as real toggle buttons with pressed state and labels', async () => {
    const { wrapper } = await mountRow()
    const toggles = wrapper.findAll('[data-testid="day-toggle"]')

    expect(toggles).toHaveLength(7)
    expect(toggles.every(t => t.element.tagName === 'BUTTON')).toBe(true)
    expect(toggles.map(t => t.attributes('aria-pressed'))).toEqual(['false', 'false', 'false', 'false', 'true', 'true', 'false'])
    expect(toggles[4]!.attributes('aria-label')).toBe('Read, Tue 8 Dec')
    expect(toggles[0]!.attributes('aria-label')).toBe('Read, Fri 4 Dec')
    expect(toggles[6]!.attributes('aria-current')).toBe('date') // today, the last one
    expect(toggles[5]!.attributes('aria-current')).toBeUndefined()
  })

  it('shows the current and longest streak', async () => {
    const { wrapper } = await mountRow()
    expect(wrapper.get('[data-testid="streaks"]').text()).toBe('Current streak: 2 · Longest: 5')
  })

  it('ticks an unticked day and unticks a ticked one', async () => {
    const { wrapper, toggleDay } = await mountRow()
    const toggles = wrapper.findAll('[data-testid="day-toggle"]')

    await toggles[6]!.trigger('click') // Thu 10 Dec, not done
    await flushPromises()
    await toggles[4]!.trigger('click') // Tue 8 Dec, done
    await flushPromises()

    expect(toggleDay).toHaveBeenNthCalledWith(1, 7, '2026-12-10', true)
    expect(toggleDay).toHaveBeenNthCalledWith(2, 7, '2026-12-08', false)
  })

  it('ignores a second click while that day is still saving', async () => {
    let finish!: () => void
    const toggleDay = vi.fn(() => new Promise<void>((resolve) => {
      finish = resolve
    }))
    const { wrapper } = await mountRow({ toggleDay })
    const today = wrapper.findAll('[data-testid="day-toggle"]')[6]!

    await today.trigger('click')
    await today.trigger('click')
    finish()
    await flushPromises()

    expect(toggleDay).toHaveBeenCalledTimes(1)
  })

  it('shows the API message when saving a day fails', async () => {
    const toggleDay = vi.fn().mockRejectedValue({ data: { status: 502, detail: 'The API is not reachable.' } })
    const { wrapper } = await mountRow({ toggleDay })

    await wrapper.findAll('[data-testid="day-toggle"]')[6]!.trigger('click')
    await flushPromises()

    expect(wrapper.get('[role="alert"]').text()).toBe('Couldn\'t save Thu 10 Dec: The API is not reachable.')
  })
})
