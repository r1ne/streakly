/** Shapes of the habits API (AGENTS.md "API contract"). Dates are YYYY-MM-DD strings. */

export interface Habit {
  id: number
  name: string
  createdAt: string
}

export interface DayStatus {
  day: string
  done: boolean
}

export interface HabitSummary extends Habit {
  currentStreak: number
  longestStreak: number
  last7Days: DayStatus[]
}
