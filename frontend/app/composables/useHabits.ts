import type { Habit, HabitSummary } from '~/types/habit'

/**
 * The habit list and the actions on it.
 *
 * "today" is the browser's local date. Server-side rendering only knows the server's date,
 * so the first render uses that; once mounted in the browser, `today` switches to the
 * browser's date and the list refetches if the two differ.
 */
export async function useHabits() {
  const today = useState('today', () => toLocalIsoDate())

  const { data, refresh, error } = await useFetch<HabitSummary[]>('/api/habits', {
    key: 'habits',
    query: { today },
    default: () => [],
  })

  onMounted(() => {
    today.value = toLocalIsoDate()
  })

  async function create(name: string) {
    await $fetch<Habit>('/api/habits', { method: 'POST', body: { name } })
    await refresh()
  }

  async function rename(id: number, name: string) {
    await $fetch<Habit>(`/api/habits/${id}`, { method: 'PATCH', body: { name } })
    await refresh()
  }

  async function remove(id: number) {
    await $fetch(`/api/habits/${id}`, { method: 'DELETE' })
    await refresh()
  }

  return { habits: data, error, today, refresh, create, rename, remove }
}
