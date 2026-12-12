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
  const { handleUnauthorized } = useAuth()

  const { data, refresh, error } = await useFetch<HabitSummary[]>('/api/habits', {
    key: 'habits',
    query: { today },
    default: () => [],
  })

  onMounted(() => {
    today.value = toLocalIsoDate()
  })

  // An expired session shows up as a 401 on any call: go to the login page.
  watch(error, (e) => {
    if (e) handleUnauthorized(e)
  }, { immediate: true })

  /** Runs an API call; a 401 also sends the visitor to /login. The error is rethrown either way. */
  async function call<T>(request: () => Promise<T>): Promise<T> {
    try {
      return await request()
    }
    catch (e) {
      await handleUnauthorized(e)
      throw e
    }
  }

  async function create(name: string) {
    await call(() => $fetch<Habit>('/api/habits', { method: 'POST', body: { name } }))
    await refresh()
  }

  async function rename(id: number, name: string) {
    await call(() => $fetch<Habit>(`/api/habits/${id}`, { method: 'PATCH', body: { name } }))
    await refresh()
  }

  async function remove(id: number) {
    await call(() => $fetch(`/api/habits/${id}`, { method: 'DELETE' }))
    await refresh()
  }

  /** Sets one day's done flag. useFetch data is a shallow ref, so the list is replaced, not mutated. */
  function setDone(id: number, day: string, done: boolean) {
    data.value = data.value.map(habit => habit.id !== id
      ? habit
      : { ...habit, last7Days: habit.last7Days.map(d => (d.day === day ? { ...d, done } : d)) })
  }

  /**
   * Ticks (done = true) or unticks a day. The button flips at once; the server's answer
   * then refreshes the streaks. If the call fails the day flips back and the error is
   * rethrown so the row can show it.
   */
  async function toggleDay(id: number, day: string, done: boolean) {
    setDone(id, day, done)
    try {
      await call(() => $fetch(`/api/habits/${id}/check-ins/${day}`, { method: done ? 'PUT' : 'DELETE' }))
    }
    catch (error) {
      setDone(id, day, !done)
      throw error
    }
    await refresh()
  }

  return { habits: data, error, today, refresh, create, rename, remove, toggleDay }
}
