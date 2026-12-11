package dev.streakly.habit;

import dev.streakly.habit.HabitDtos.DayStatus;
import dev.streakly.habit.HabitDtos.HabitSummary;
import java.time.LocalDate;
import java.util.List;
import java.util.stream.IntStream;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class HabitService {

  private final HabitRepository habits;

  public HabitService(HabitRepository habits) {
    this.habits = habits;
  }

  public Habit create(String rawName) {
    return habits.save(new Habit(HabitName.of(rawName)));
  }

  /** Oldest first. Streaks are 0 and no day is done until check-ins exist (F07). */
  @Transactional(readOnly = true)
  public List<HabitSummary> list(LocalDate today) {
    List<DayStatus> last7Days =
        IntStream.rangeClosed(0, 6)
            .mapToObj(back -> new DayStatus(today.minusDays(6 - back), false))
            .toList();
    return habits.findAllByOrderByCreatedAtAscIdAsc().stream()
        .map(h -> new HabitSummary(h.getId(), h.getName(), h.getCreatedAt(), 0, 0, last7Days))
        .toList();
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
