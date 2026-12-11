<script setup lang="ts">
const props = defineProps<{
  submit: (name: string) => Promise<void>
}>()

const name = ref('')
const pending = ref(false)
const errorMessage = ref('')

async function onSubmit() {
  pending.value = true
  errorMessage.value = ''
  try {
    await props.submit(name.value)
    name.value = ''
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
  <form
    class="add-habit"
    data-testid="add-habit-form"
    @submit.prevent="onSubmit"
  >
    <label for="new-habit-name">New habit</label>
    <div class="add-habit__row">
      <input
        id="new-habit-name"
        v-model="name"
        type="text"
        autocomplete="off"
        placeholder="e.g. Read 10 pages"
        :aria-invalid="errorMessage ? 'true' : undefined"
        aria-describedby="new-habit-error"
      >
      <button
        type="submit"
        :disabled="pending"
      >
        Add
      </button>
    </div>
    <p
      v-if="errorMessage"
      id="new-habit-error"
      class="add-habit__error"
      role="alert"
    >
      {{ errorMessage }}
    </p>
  </form>
</template>

<style scoped>
.add-habit {
  display: grid;
  gap: 0.35rem;
  margin-bottom: 1.5rem;
}
.add-habit label {
  font-weight: 600;
}
.add-habit__row {
  display: flex;
  gap: 0.5rem;
}
.add-habit__row input {
  flex: 1;
  min-width: 0;
  padding: 0.5rem 0.6rem;
  font: inherit;
  border: 1px solid #b8b8c0;
  border-radius: 6px;
}
.add-habit__row input[aria-invalid='true'] {
  border-color: #b42318;
}
.add-habit__error {
  margin: 0;
  color: #b42318;
  font-size: 0.9rem;
}
button {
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
