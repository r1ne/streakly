package dev.streakly.habit;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

/** Request and response bodies of the habits API (see AGENTS.md "API contract"). */
public final class HabitDtos {

  private HabitDtos() {}

  public record HabitRequest(String name) {}

  public record HabitResponse(long id, String name, Instant createdAt) {
    static HabitResponse from(Habit habit) {
      return new HabitResponse(habit.getId(), habit.getName(), habit.getCreatedAt());
    }
  }

  public record DayStatus(LocalDate day, boolean done) {}

  public record HabitSummary(
      long id,
      String name,
      Instant createdAt,
      int currentStreak,
      int longestStreak,
      List<DayStatus> last7Days) {}
}
