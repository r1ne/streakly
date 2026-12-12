<script setup lang="ts">
const props = defineProps<{
  submitLabel: string
  /** "current-password" for logging in, "new-password" for signing up. */
  passwordAutocomplete: 'current-password' | 'new-password'
  passwordHint?: string
  submit: (email: string, password: string) => Promise<void>
}>()

const id = useId()
const email = ref('')
const password = ref('')
const pending = ref(false)
const errorMessage = ref('')

async function onSubmit() {
  pending.value = true
  errorMessage.value = ''
  try {
    await props.submit(email.value, password.value)
  }
  catch (error) {
    errorMessage.value = problemMessage(error)
  }
  finally {
    pending.value = false
  }
}
</script>

<template>
  <!-- novalidate: the API's messages are the single source of the rules. -->
  <form
    class="auth-form"
    data-testid="auth-form"
    novalidate
    @submit.prevent="onSubmit"
  >
    <label :for="`${id}-email`">Email</label>
    <input
      :id="`${id}-email`"
      v-model="email"
      type="email"
      autocomplete="email"
      required
      :aria-invalid="errorMessage ? 'true' : undefined"
      :aria-describedby="errorMessage ? `${id}-error` : undefined"
    >

    <label :for="`${id}-password`">Password</label>
    <input
      :id="`${id}-password`"
      v-model="password"
      type="password"
      :autocomplete="passwordAutocomplete"
      required
      :aria-invalid="errorMessage ? 'true' : undefined"
      :aria-describedby="[passwordHint ? `${id}-hint` : '', errorMessage ? `${id}-error` : ''].join(' ').trim() || undefined"
    >
    <p
      v-if="passwordHint"
      :id="`${id}-hint`"
      class="auth-form__hint"
    >
      {{ passwordHint }}
    </p>

    <p
      v-if="errorMessage"
      :id="`${id}-error`"
      class="auth-form__error"
      role="alert"
    >
      {{ errorMessage }}
    </p>

    <button
      type="submit"
      :disabled="pending"
    >
      {{ submitLabel }}
    </button>
  </form>
</template>

<style scoped>
.auth-form {
  display: grid;
  gap: 0.35rem;
  max-width: 22rem;
}
label {
  font-weight: 600;
  margin-top: 0.5rem;
}
input {
  padding: 0.5rem 0.6rem;
  font: inherit;
  border: 1px solid #b8b8c0;
  border-radius: 6px;
}
input[aria-invalid='true'] {
  border-color: #b42318;
}
.auth-form__hint {
  margin: 0;
  color: #6b6b76;
  font-size: 0.9rem;
}
.auth-form__error {
  margin: 0.25rem 0 0;
  color: #b42318;
  font-size: 0.9rem;
}
button {
  justify-self: start;
  margin-top: 0.75rem;
  padding: 0.5rem 0.9rem;
  font: inherit;
  border: 1px solid #3b5bdb;
  border-radius: 6px;
  background: #3b5bdb;
  color: #fff;
  cursor: pointer;
}
button:disabled {
  opacity: 0.6;
  cursor: default;
}
</style>
