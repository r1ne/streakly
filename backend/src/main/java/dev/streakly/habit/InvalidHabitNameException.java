package dev.streakly.habit;

public class InvalidHabitNameException extends RuntimeException {

  public InvalidHabitNameException(String message) {
    super(message);
  }
}
