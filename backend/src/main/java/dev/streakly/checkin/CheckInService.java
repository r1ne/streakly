package dev.streakly.checkin;

import dev.streakly.habit.HabitNotFoundException;
import dev.streakly.habit.HabitRepository;
import java.time.LocalDate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class CheckInService {

  private final CheckInRepository checkIns;
  private final HabitRepository habits;
  private final FutureDayRule futureDayRule;

  public CheckInService(
      CheckInRepository checkIns, HabitRepository habits, FutureDayRule futureDayRule) {
    this.checkIns = checkIns;
    this.habits = habits;
    this.futureDayRule = futureDayRule;
  }

  /** Ticks the habit off for {@code day}. Doing it twice is fine. */
  public void checkIn(long habitId, LocalDate day) {
    if (futureDayRule.isTooFarAhead(day)) {
      throw new FutureDayException(day);
    }
    requireHabit(habitId);
    checkIns.insertIfAbsent(habitId, day);
  }

  /** Unticks {@code day}. Unticking a day that isn't ticked is fine. */
  public void undo(long habitId, LocalDate day) {
    requireHabit(habitId);
    checkIns.deleteByHabitIdAndDay(habitId, day);
  }

  private void requireHabit(long habitId) {
    if (!habits.existsById(habitId)) {
      throw new HabitNotFoundException(habitId);
    }
  }
}
