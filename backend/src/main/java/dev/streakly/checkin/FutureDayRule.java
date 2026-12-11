package dev.streakly.checkin;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneOffset;
import org.springframework.stereotype.Component;

/**
 * A check-in day is "in the future" if it is later than the server's UTC date plus one day. The
 * slack lets clients in any time zone tick off their own today (AGENTS.md "Future check").
 */
@Component
public class FutureDayRule {

  private final Clock clock;

  public FutureDayRule(Clock clock) {
    this.clock = clock;
  }

  public boolean isTooFarAhead(LocalDate day) {
    LocalDate latestAllowed = LocalDate.now(clock.withZone(ZoneOffset.UTC)).plusDays(1);
    return day.isAfter(latestAllowed);
  }
}
