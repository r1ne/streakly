package dev.streakly.streak;

import java.time.LocalDate;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.IntStream;

/**
 * Streaks for one habit, relative to the client's {@code today} (AGENTS.md "Streak rules"). Pure
 * logic: no Spring, no clock, no time zones.
 */
public final class StreakCalculator {

  public record Day(LocalDate day, boolean done) {}

  public record Streaks(int current, int longest, List<Day> last7Days) {}

  private StreakCalculator() {}

  public static Streaks calculate(Collection<LocalDate> checkedDays, LocalDate today) {
    Set<LocalDate> checked = new HashSet<>(checkedDays);
    return new Streaks(current(checked, today), longest(checked), last7Days(checked, today));
  }

  /**
   * Consecutive checked days ending on today; if today isn't checked yet, ending on yesterday, so a
   * streak doesn't drop to 0 in the morning.
   */
  private static int current(Set<LocalDate> checked, LocalDate today) {
    LocalDate day = checked.contains(today) ? today : today.minusDays(1);
    int streak = 0;
    while (checked.contains(day)) {
      streak++;
      day = day.minusDays(1);
    }
    return streak;
  }

  /** Longest run of consecutive checked days ever. */
  private static int longest(Set<LocalDate> checked) {
    int longest = 0;
    for (LocalDate start : checked) {
      if (checked.contains(start.minusDays(1))) {
        continue; // not the first day of a run
      }
      int run = 0;
      for (LocalDate day = start; checked.contains(day); day = day.plusDays(1)) {
        run++;
      }
      longest = Math.max(longest, run);
    }
    return longest;
  }

  /** Today and the six days before it, oldest first. */
  private static List<Day> last7Days(Set<LocalDate> checked, LocalDate today) {
    return IntStream.rangeClosed(0, 6)
        .mapToObj(i -> today.minusDays(6 - i))
        .map(day -> new Day(day, checked.contains(day)))
        .toList();
  }
}
