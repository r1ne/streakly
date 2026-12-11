package dev.streakly.checkin;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class FutureDayRuleTest {

  private static final LocalDate UTC_TODAY = LocalDate.of(2026, 12, 10);

  private static FutureDayRule at(String instant) {
    return new FutureDayRule(Clock.fixed(Instant.parse(instant), ZoneOffset.UTC));
  }

  @ParameterizedTest
  @ValueSource(strings = {"2026-12-10T00:30:00Z", "2026-12-10T12:00:00Z", "2026-12-10T23:30:00Z"})
  void utcTodayPlusOneIsAllowedPlusTwoIsNot(String now) {
    FutureDayRule rule = at(now);
    assertThat(rule.isTooFarAhead(UTC_TODAY)).isFalse();
    assertThat(rule.isTooFarAhead(UTC_TODAY.plusDays(1))).isFalse();
    assertThat(rule.isTooFarAhead(UTC_TODAY.plusDays(2))).isTrue();
  }

  @Test
  void pastDaysAreAllowed() {
    FutureDayRule rule = at("2026-12-10T12:00:00Z");
    assertThat(rule.isTooFarAhead(UTC_TODAY.minusDays(1))).isFalse();
    assertThat(rule.isTooFarAhead(LocalDate.of(2000, 1, 1))).isFalse();
  }

  @Test
  void theClocksOwnZoneIsIgnoredOnlyUtcCounts() {
    // 2026-12-10T23:30Z is already Dec 11 in Tokyo; the rule still uses the UTC date (Dec 10).
    Clock tokyo = Clock.fixed(Instant.parse("2026-12-10T23:30:00Z"), ZoneId.of("Asia/Tokyo"));
    FutureDayRule rule = new FutureDayRule(tokyo);
    assertThat(rule.isTooFarAhead(UTC_TODAY.plusDays(1))).isFalse();
    assertThat(rule.isTooFarAhead(UTC_TODAY.plusDays(2))).isTrue();
  }
}
