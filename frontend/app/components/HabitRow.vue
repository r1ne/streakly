<script setup lang="ts">
import type { Habit } from '~/types/habit'

const props = defineProps<{
  habit: Habit
  rename: (id: number, name: string) => Promise<void>
  remove: (id: number) => Promise<void>
}>()

type Mode = 'view' | 'edit' | 'confirm-delete'
const mode = ref<Mode>('view')
const draft = ref('')
const pending = ref(false)
const errorMessage = ref('')

const nameInput = ref<HTMLInputElement | null>(null)
const cancelDeleteButton = ref<HTMLButtonElement | null>(null)

async function startEdit() {
  draft.value = props.habit.name
  errorMessage.value = ''
  mode.value = 'edit'
  await nextTick()
  nameInput.value?.focus()
  nameInput.value?.select()
}

function cancelEdit() {
  mode.value = 'view'
  errorMessage.value = ''
}

async function saveEdit() {
  if (pending.value) return
  pending.value = true
  errorMessage.value = ''
  try {
    await props.rename(props.habit.id, draft.value)
    mode.value = 'view'
  }
  catch (error) {
    errorMessage.value = problemMessage(error)
  }
  finally {
    pending.value = false
  }
}

async function askDelete() {
  errorMessage.value = ''
  mode.value = 'confirm-delete'
  await nextTick()
  // Focus the safe choice, so a stray Enter doesn't delete.
  cancelDeleteButton.value?.focus()
}

async function confirmDelete() {
  pending.value = true
  errorMessage.value = ''
  try {
    await props.remove(props.habit.id)
  }
  catch (error) {
    errorMessage.value = problemMessage(error)
    mode.value = 'view'
  }
  finally {
    pending.value = false
  }
}
</script>

<template>
  <li
    class="habit"
    data-testid="habit-row"
  >
    <template v-if="mode === 'edit'">
      <label
        class="visually-hidden"
        :for="`habit-name-${habit.id}`"
      >Rename {{ habit.name }}</label>
      <input
        :id="`habit-name-${habit.id}`"
        ref="nameInput"
        v-model="draft"
        class="habit__input"
        type="text"
        autocomplete="off"
        :disabled="pending"
        @keydown.enter.prevent="saveEdit"
        @keydown.esc.prevent="cancelEdit"
      >
      <span class="habit__hint">Enter to save, Esc to cancel</span>
    </template>

    <template v-else>
      <span
        class="habit__name"
        data-testid="habit-name"
      >{{ habit.name }}</span>
      <div
        v-if="mode === 'view'"
        class="habit__actions"
      >
        <button
          type="button"
          :aria-label="`Rename ${habit.name}`"
          @click="startEdit"
        >
          Rename
        </button>
        <button
          type="button"
          class="danger"
          :aria-label="`Delete ${habit.name}`"
          @click="askDelete"
        >
          Delete
        </button>
      </div>
      <div
        v-else
        class="habit__confirm"
        role="group"
        :aria-label="`Confirm deleting ${habit.name}`"
      >
        <span>Delete “{{ habit.name }}”?</span>
        <button
          type="button"
          class="danger"
          :disabled="pending"
          @click="confirmDelete"
        >
          Yes, delete
        </button>
        <button
          ref="cancelDeleteButton"
          type="button"
          :disabled="pending"
          @click="mode = 'view'"
        >
          Cancel
        </button>
      </div>
    </template>

    <p
      v-if="errorMessage"
      class="habit__error"
      role="alert"
    >
      {{ errorMessage }}
    </p>
  </li>
</template>

<style scoped>
.habit {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 0.5rem 0.75rem;
  padding: 0.75rem 0;
  border-bottom: 1px solid #e4e4e9;
}
.habit__name {
  flex: 1;
  min-width: 8rem;
  font-weight: 600;
  overflow-wrap: anywhere;
}
.habit__input {
  flex: 1;
  min-width: 8rem;
  padding: 0.4rem 0.5rem;
  font: inherit;
  border: 1px solid #3b5bdb;
  border-radius: 6px;
}
.habit__hint {
  color: #6b6b76;
  font-size: 0.8rem;
}
.habit__actions,
.habit__confirm {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 0.4rem;
}
.habit__error {
  flex-basis: 100%;
  margin: 0;
  color: #b42318;
  font-size: 0.9rem;
}
button {
  padding: 0.3rem 0.7rem;
  font: inherit;
  font-size: 0.9rem;
  border: 1px solid #b8b8c0;
  border-radius: 6px;
  background: #fff;
  cursor: pointer;
}
button.danger {
  border-color: #b42318;
  color: #b42318;
}
button:disabled {
  opacity: 0.6;
  cursor: default;
}
.visually-hidden {
  position: absolute;
  width: 1px;
  height: 1px;
  overflow: hidden;
  clip: rect(0 0 0 0);
  white-space: nowrap;
}
</style>
