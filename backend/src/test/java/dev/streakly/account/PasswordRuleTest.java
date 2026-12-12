package dev.streakly.account;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

/** The password rule on its own: no Spring, no database. */
class PasswordRuleTest {

  @ParameterizedTest
  @NullSource
  @ValueSource(strings = {"", "1234567", "short"})
  void fewerThanEightCharactersIsRejected(String password) {
    assertThatThrownBy(() -> PasswordRule.check(password))
        .isInstanceOf(InvalidCredentialsFormatException.class);
  }

  @Test
  void eightCharactersIsEnoughWithNoCompositionRules() {
    assertThatCode(() -> PasswordRule.check("abcdefgh")).doesNotThrowAnyException();
    assertThatCode(() -> PasswordRule.check("        ")).doesNotThrowAnyException();
  }

  @Test
  void seventyTwoBytesIsTheLimitBecauseBcryptIgnoresTheRest() {
    assertThatCode(() -> PasswordRule.check("x".repeat(72))).doesNotThrowAnyException();
    assertThatThrownBy(() -> PasswordRule.check("x".repeat(73)))
        .isInstanceOf(InvalidCredentialsFormatException.class);
  }

  @Test
  void theLimitCountsUtf8Bytes() {
    String eighteenEmoji = "🏃".repeat(18); // 18 characters, 72 bytes
    assertThatCode(() -> PasswordRule.check(eighteenEmoji)).doesNotThrowAnyException();
    assertThatThrownBy(() -> PasswordRule.check(eighteenEmoji + "x"))
        .isInstanceOf(InvalidCredentialsFormatException.class);
  }

  @Test
  void lengthCountsCharactersNotUtf16Units() {
    // 4 emoji are 8 UTF-16 units but only 4 characters.
    assertThatThrownBy(() -> PasswordRule.check("🏃".repeat(4)))
        .isInstanceOf(InvalidCredentialsFormatException.class);
  }
}
