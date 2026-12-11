package dev.streakly.habit;

/**
 * A valid habit name: surrounding whitespace removed, not blank, at most 60 characters. Length is
 * counted in Unicode code points, as Postgres counts varchar(60), so an emoji counts as one.
 */
public record HabitName(String value) {

  public static final int MAX_LENGTH = 60;

  public HabitName {
    if (value == null) {
      throw new InvalidHabitNameException("Name is required.");
    }
    value = value.strip();
    if (value.isEmpty()) {
      throw new InvalidHabitNameException("Name must not be blank.");
    }
    if (value.codePointCount(0, value.length()) > MAX_LENGTH) {
      throw new InvalidHabitNameException("Name must be at most " + MAX_LENGTH + " characters.");
    }
  }

  public static HabitName of(String raw) {
    return new HabitName(raw);
  }
}
