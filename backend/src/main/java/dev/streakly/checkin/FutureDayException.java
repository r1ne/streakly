package dev.streakly.checkin;

import java.time.LocalDate;

public class FutureDayException extends RuntimeException {

  public FutureDayException(LocalDate day) {
    super(day + " is in the future; you can tick off at most one day past today (UTC).");
  }
}
