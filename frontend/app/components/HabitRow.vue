<script setup lang="ts">
import type { DayStatus, HabitSummary } from '~/types/habit'

const props = defineProps<{
  habit: HabitSummary
  rename: (id: number, name: string) => Promise<void>
  remove: (id: number) => Promise<void>
  toggleDay: (id: number, day: string, done: boolean) => Promise<void>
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

/** Days with a request in flight; a second click on one of them is ignored. */
const pendingDays = ref(new Set<string>())

async function onDayClick(status: DayStatus) {
  if (pendingDays.value.has(status.day)) return
  pendingDays.value.add(status.day)
  errorMessage.value = ''
  try {
    await props.toggleDay(props.habit.id, status.day, !status.done)
  }
  catch (error) {
    const { weekday, day, month } = dayParts(status.day)
    errorMessage.value = `Couldn't save ${weekday} ${day} ${month}: ${problemMessage(error)}`
  }
  finally {
    pendingDays.value.delete(status.day)
  }
}

const lastIndex = computed(() => props.habit.last7Days.length - 1)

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
    <div class="habit__top">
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
    </div>

    <div
      class="habit__days"
      role="group"
      :aria-label="`${habit.name}, last 7 days`"
    >
      <button
        v-for="(status, index) in habit.last7Days"
        :key="status.day"
        type="button"
        class="day"
        :class="{ 'day--done': status.done, 'day--today': index === lastIndex }"
        :aria-pressed="status.done ? 'true' : 'false'"
        :aria-label="dayLabel(habit.name, status.day)"
        :aria-current="index === lastIndex ? 'date' : undefined"
        data-testid="day-toggle"
        @click="onDayClick(status)"
      >
        <span
          class="day__weekday"
          aria-hidden="true"
        >{{ dayParts(status.day).weekday }}</span>
        <span
          class="day__number"
          aria-hidden="true"
        >{{ status.done ? '✓' : dayParts(status.day).day }}</span>
      </button>
    </div>

    <p
      class="habit__streaks"
      data-testid="streaks"
    >
      Current streak: <strong>{{ habit.currentStreak }}</strong> · Longest: <strong>{{ habit.longestStreak }}</strong>
    </p>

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
  display: grid;
  gap: 0.6rem;
  padding: 0.9rem 0;
  border-bottom: 1px solid #e4e4e9;
}
.habit__top {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 0.5rem 0.75rem;
}
.habit__days {
  display: grid;
  grid-template-columns: repeat(7, minmax(2.5rem, 1fr));
  gap: 0.3rem;
  max-width: 24rem;
}
.day {
  display: grid;
  justify-items: center;
  gap: 0.1rem;
  min-height: 2.75rem;
  padding: 0.25rem 0;
  font-size: 0.75rem;
  line-height: 1.1;
  border: 1px solid #c9c9d1;
  border-radius: 8px;
  background: #fff;
  color: #3a3a44;
}
.day__number {
  font-size: 0.95rem;
  font-weight: 600;
}
.day--done {
  border-color: #2f9e44;
  background: #2f9e44;
  color: #fff;
}
.day--today {
  outline: 2px solid #3b5bdb;
  outline-offset: 1px;
}
.day:focus-visible {
  outline: 3px solid #1c7ed6;
  outline-offset: 2px;
}
.habit__streaks {
  margin: 0;
  color: #4a4a55;
  font-size: 0.9rem;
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
