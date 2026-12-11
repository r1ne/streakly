import { describe, expect, it, vi } from 'vitest'
import { flushPromises } from '@vue/test-utils'
import { mountSuspended } from '@nuxt/test-utils/runtime'
import AddHabitForm from '~/components/AddHabitForm.vue'

describe('AddHabitForm', () => {
  it('submits the typed name and clears the input', async () => {
    const submit = vi.fn().mockResolvedValue(undefined)
    const wrapper = await mountSuspended(AddHabitForm, { props: { submit } })

    await wrapper.get('input').setValue('Read')
    await wrapper.get('form').trigger('submit')
    await flushPromises()

    expect(submit).toHaveBeenCalledWith('Read')
    expect((wrapper.get('input').element as HTMLInputElement).value).toBe('')
    expect(wrapper.find('[role="alert"]').exists()).toBe(false)
  })

  it('shows the API validation message next to the form and keeps the text', async () => {
    const submit = vi.fn().mockRejectedValue({ data: { status: 400, detail: 'Name must not be blank.' } })
    const wrapper = await mountSuspended(AddHabitForm, { props: { submit } })

    await wrapper.get('input').setValue('   ')
    await wrapper.get('form').trigger('submit')
    await flushPromises()

    expect(wrapper.get('[role="alert"]').text()).toBe('Name must not be blank.')
    expect(wrapper.get('input').attributes('aria-invalid')).toBe('true')
    expect((wrapper.get('input').element as HTMLInputElement).value).toBe('   ')
  })

  it('disables the button while the request is pending', async () => {
    let finish!: () => void
    const submit = vi.fn(() => new Promise<void>((resolve) => {
      finish = resolve
    }))
    const wrapper = await mountSuspended(AddHabitForm, { props: { submit } })

    await wrapper.get('input').setValue('Run')
    await wrapper.get('form').trigger('submit')
    expect(wrapper.get('button').attributes('disabled')).toBeDefined()

    finish()
    await flushPromises()
    expect(wrapper.get('button').attributes('disabled')).toBeUndefined()
  })
})
