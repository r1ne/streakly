package dev.streakly.streak;

import static org.assertj.core.api.Assertions.assertThat;

import dev.streakly.streak.StreakCalculator.Day;
import dev.streakly.streak.StreakCalculator.Streaks;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class StreakCalculatorTest {

  private static final LocalDate TODAY = LocalDate.of(2026, 12, 10);

  private static Streaks calc(LocalDate today, LocalDate... checked) {
    return StreakCalculator.calculate(List.of(checked), today);
  }

  private static LocalDate daysAgo(int n) {
    return TODAY.minusDays(n);
  }

  @Test
  void noCheckIns() {
    Streaks s = calc(TODAY);
    assertThat(s.current()).isZero();
    assertThat(s.longest()).isZero();
    assertThat(s.last7Days()).hasSize(7).extracting(Day::done).containsOnly(false);
  }

  @Nested
  class CurrentStreak {

    @Test
    void todayChecked() {
      assertThat(calc(TODAY, TODAY).current()).isEqualTo(1);
      assertThat(calc(TODAY, TODAY, daysAgo(1), daysAgo(2)).current()).isEqualTo(3);
    }

    @Test
    void todayNotCheckedButYesterdayIsCountsBackFromYesterday() {
      assertThat(calc(TODAY, daysAgo(1)).current()).isEqualTo(1);
      assertThat(calc(TODAY, daysAgo(1), daysAgo(2), daysAgo(3)).current()).isEqualTo(3);
    }

    @Test
    void neitherTodayNorYesterdayCheckedIsZero() {
      assertThat(calc(TODAY, daysAgo(2), daysAgo(3)).current()).isZero();
    }

    @Test
    void aGapBreaksTheStreak() {
      assertThat(calc(TODAY, TODAY, daysAgo(1), daysAgo(3), daysAgo(4), daysAgo(5)).current())
          .isEqualTo(2);
    }

    @Test
    void aCheckInAfterTodayDoesNotCount() {
      assertThat(calc(TODAY, TODAY.plusDays(1)).current()).isZero();
      assertThat(calc(TODAY, TODAY.plusDays(1), TODAY).current()).isEqualTo(1);
    }
  }

  @Nested
  class LongestStreak {

    @Test
    void longestRunInThePastIsKeptWhenTheCurrentOneIsShorter() {
      Streaks s =
          calc(
              TODAY,
              TODAY, // current run: 1
              daysAgo(10),
              daysAgo(11),
              daysAgo(12),
              daysAgo(13)); // past run: 4
      assertThat(s.current()).isEqualTo(1);
      assertThat(s.longest()).isEqualTo(4);
    }

    @Test
    void longestIncludesTheCurrentRun() {
      Streaks s = calc(TODAY, TODAY, daysAgo(1), daysAgo(2), daysAgo(10));
      assertThat(s.current()).isEqualTo(3);
      assertThat(s.longest()).isEqualTo(3);
    }

    @Test
    void aSingleOldCheckInIsALongestOfOne() {
      Streaks s = calc(TODAY, daysAgo(30));
      assertThat(s.current()).isZero();
      assertThat(s.longest()).isEqualTo(1);
    }
  }

  @Nested
  class CalendarBoundaries {

    @Test
    void acrossAMonthBoundary() {
      LocalDate dec1 = LocalDate.of(2026, 12, 1);
      Streaks s = calc(dec1, dec1, LocalDate.of(2026, 11, 30), LocalDate.of(2026, 11, 29));
      assertThat(s.current()).isEqualTo(3);
      assertThat(s.longest()).isEqualTo(3);
    }

    @Test
    void acrossTheEndOfFebruaryInACommonYear() {
      LocalDate mar1 = LocalDate.of(2027, 3, 1);
      assertThat(calc(mar1, mar1, LocalDate.of(2027, 2, 28)).current()).isEqualTo(2);
    }

    @Test
    void acrossALeapDay() {
      LocalDate mar1 = LocalDate.of(2028, 3, 1);
      Streaks s = calc(mar1, mar1, LocalDate.of(2028, 2, 29), LocalDate.of(2028, 2, 28));
      assertThat(s.current()).isEqualTo(3);
      // Without Feb 29 checked, Feb 28 and Mar 1 are not consecutive.
      assertThat(calc(mar1, mar1, LocalDate.of(2028, 2, 28)).current()).isEqualTo(1);
    }

    @Test
    void acrossAYearBoundary() {
      LocalDate jan2 = LocalDate.of(2027, 1, 2);
      Streaks s =
          calc(
              jan2,
              LocalDate.of(2027, 1, 1),
              LocalDate.of(2026, 12, 31),
              LocalDate.of(2026, 12, 30));
      assertThat(s.current()).isEqualTo(3); // today (Jan 2) not checked: counts from Jan 1
      assertThat(s.longest()).isEqualTo(3);
    }
  }

  @Test
  void inputOrderAndDuplicatesDoNotMatter() {
    Streaks s = calc(TODAY, daysAgo(2), TODAY, daysAgo(1), TODAY, daysAgo(2));
    assertThat(s.current()).isEqualTo(3);
    assertThat(s.longest()).isEqualTo(3);
  }

  @Test
  void last7DaysAreTodayAndTheSixDaysBeforeOldestFirst() {
    Streaks s = calc(TODAY, TODAY, daysAgo(2), daysAgo(6), daysAgo(7), TODAY.plusDays(1));
    assertThat(s.last7Days())
        .containsExactly(
            new Day(daysAgo(6), true),
            new Day(daysAgo(5), false),
            new Day(daysAgo(4), false),
            new Day(daysAgo(3), false),
            new Day(daysAgo(2), true),
            new Day(daysAgo(1), false),
            new Day(TODAY, true));
  }

  @Test
  void last7DaysCrossesAYearBoundary() {
    LocalDate jan3 = LocalDate.of(2027, 1, 3);
    assertThat(calc(jan3).last7Days())
        .extracting(Day::day)
        .containsExactly(
            LocalDate.of(2026, 12, 28),
            LocalDate.of(2026, 12, 29),
            LocalDate.of(2026, 12, 30),
            LocalDate.of(2026, 12, 31),
            LocalDate.of(2027, 1, 1),
            LocalDate.of(2027, 1, 2),
            jan3);
  }
}
