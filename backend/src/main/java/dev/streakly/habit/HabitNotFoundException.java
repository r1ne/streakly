package dev.streakly.habit;

public class HabitNotFoundException extends RuntimeException {

  public HabitNotFoundException(long id) {
    super("Habit " + id + " does not exist.");
  }
}
