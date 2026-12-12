import { describe, expect, it, vi } from 'vitest'
import { flushPromises } from '@vue/test-utils'
import { mountSuspended } from '@nuxt/test-utils/runtime'
import AuthForm from '~/components/AuthForm.vue'

const baseProps = { submitLabel: 'Log in', passwordAutocomplete: 'current-password' as const }

describe('AuthForm', () => {
  it('submits the email and password as typed', async () => {
    const submit = vi.fn().mockResolvedValue(undefined)
    const wrapper = await mountSuspended(AuthForm, { props: { ...baseProps, submit } })

    await wrapper.get('input[type="email"]').setValue('ann@example.test')
    await wrapper.get('input[type="password"]').setValue(' secret password ')
    await wrapper.get('form').trigger('submit')
    await flushPromises()

    expect(submit).toHaveBeenCalledWith('ann@example.test', ' secret password ')
    expect(wrapper.find('[role="alert"]').exists()).toBe(false)
  })

  it('labels both fields and sets the password autocomplete', async () => {
    const wrapper = await mountSuspended(AuthForm, {
      props: { ...baseProps, passwordAutocomplete: 'new-password', passwordHint: 'At least 8 characters.', submit: vi.fn() },
    })

    const labels = wrapper.findAll('label')
    expect(labels.map(l => l.text())).toEqual(['Email', 'Password'])
    for (const label of labels) {
      expect(wrapper.find(`#${label.attributes('for')}`).exists()).toBe(true)
    }
    const password = wrapper.get('input[type="password"]')
    expect(password.attributes('autocomplete')).toBe('new-password')
    expect(wrapper.get(`#${password.attributes('aria-describedby')}`).text()).toBe('At least 8 characters.')
  })

  it('shows the API message and keeps what was typed', async () => {
    const submit = vi.fn().mockRejectedValue({ statusCode: 401, data: { status: 401, detail: 'Email or password is incorrect.' } })
    const wrapper = await mountSuspended(AuthForm, { props: { ...baseProps, submit } })

    await wrapper.get('input[type="email"]').setValue('ann@example.test')
    await wrapper.get('input[type="password"]').setValue('wrong password')
    await wrapper.get('form').trigger('submit')
    await flushPromises()

    expect(wrapper.get('[role="alert"]').text()).toBe('Email or password is incorrect.')
    expect(wrapper.get('input[type="email"]').attributes('aria-invalid')).toBe('true')
    expect((wrapper.get('input[type="email"]').element as HTMLInputElement).value).toBe('ann@example.test')
  })

  it('disables the button while the request is pending', async () => {
    let finish!: () => void
    const submit = vi.fn(() => new Promise<void>((resolve) => {
      finish = resolve
    }))
    const wrapper = await mountSuspended(AuthForm, { props: { ...baseProps, submit } })

    await wrapper.get('form').trigger('submit')
    expect(wrapper.get('button').attributes('disabled')).toBeDefined()

    finish()
    await flushPromises()
    expect(wrapper.get('button').attributes('disabled')).toBeUndefined()
  })
})
