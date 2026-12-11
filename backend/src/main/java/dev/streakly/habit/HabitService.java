package dev.streakly.habit;

import static java.util.stream.Collectors.groupingBy;
import static java.util.stream.Collectors.mapping;
import static java.util.stream.Collectors.toList;

import dev.streakly.checkin.CheckInDay;
import dev.streakly.checkin.CheckInRepository;
import dev.streakly.habit.HabitDtos.DayStatus;
import dev.streakly.habit.HabitDtos.HabitSummary;
import dev.streakly.streak.StreakCalculator;
import dev.streakly.streak.StreakCalculator.Streaks;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class HabitService {

  private final HabitRepository habits;
  private final CheckInRepository checkIns;

  public HabitService(HabitRepository habits, CheckInRepository checkIns) {
    this.habits = habits;
    this.checkIns = checkIns;
  }

  public Habit create(String rawName) {
    return habits.save(new Habit(HabitName.of(rawName)));
  }

  /**
   * Oldest first, with streaks relative to the client's {@code today}. Two queries whatever the
   * number of habits: all habits, then all check-ins.
   */
  @Transactional(readOnly = true)
  public List<HabitSummary> list(LocalDate today) {
    List<Habit> all = habits.findAllByOrderByCreatedAtAscIdAsc();
    Map<Long, List<LocalDate>> daysByHabit =
        checkIns.findAllDays().stream()
            .collect(groupingBy(CheckInDay::habitId, mapping(CheckInDay::day, toList())));
    return all.stream()
        .map(h -> summarise(h, daysByHabit.getOrDefault(h.getId(), List.of()), today))
        .toList();
  }

  private static HabitSummary summarise(Habit habit, List<LocalDate> days, LocalDate today) {
    Streaks streaks = StreakCalculator.calculate(days, today);
    List<DayStatus> last7Days =
        streaks.last7Days().stream().map(d -> new DayStatus(d.day(), d.done())).toList();
    return new HabitSummary(
        habit.getId(),
        habit.getName(),
        habit.getCreatedAt(),
        streaks.current(),
        streaks.longest(),
        last7Days);
  }

  public Habit rename(long id, String rawName) {
    HabitName name = HabitName.of(rawName);
    Habit habit = habits.findById(id).orElseThrow(() -> new HabitNotFoundException(id));
    habit.rename(name);
    return habit;
  }

  public void delete(long id) {
    Habit habit = habits.findById(id).orElseThrow(() -> new HabitNotFoundException(id));
    habits.delete(habit); // check-ins go with it (on delete cascade)
  }
}
