package dev.streakly.checkin;

import java.time.LocalDate;

/** The two columns the habit list needs from a check-in. */
public record CheckInDay(long habitId, LocalDate day) {}
