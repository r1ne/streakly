import { afterEach, describe, expect, it, vi } from 'vitest'
import { flushPromises } from '@vue/test-utils'
import { mountSuspended } from '@nuxt/test-utils/runtime'
import HabitRow from '~/components/HabitRow.vue'

const habit = { id: 7, name: 'Read', createdAt: '2026-12-10T08:00:00Z' }

async function mountRow(overrides: Partial<{ rename: () => Promise<void>, remove: () => Promise<void> }> = {}) {
  const rename = vi.fn().mockResolvedValue(undefined)
  const remove = vi.fn().mockResolvedValue(undefined)
  const props = { habit, rename, remove, ...overrides }
  const wrapper = await mountSuspended(HabitRow, { props })
  return { wrapper, rename: props.rename, remove: props.remove }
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
