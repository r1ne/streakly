package dev.streakly.account;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

/** The email rule on its own: no Spring, no database. */
class EmailAddressTest {

  @Test
  void isTrimmedAndLowerCased() {
    assertThat(EmailAddress.of("  Ann.Lee@Example.COM ").value()).isEqualTo("ann.lee@example.com");
  }

  @ParameterizedTest
  @ValueSource(strings = {"a@b.co", "ann+habits@mail.example.org", "x_y@sub.domain.dev"})
  void acceptsOrdinaryAddresses(String raw) {
    assertThat(EmailAddress.of(raw).value()).isEqualTo(raw);
  }

  @ParameterizedTest
  @NullSource
  @ValueSource(
      strings = {
        "",
        "   ",
        "ann",
        "ann@",
        "@example.com",
        "ann@example",
        "a b@example.com",
        "a@@b.co"
      })
  void rejectsMissingOrMalformedAddresses(String raw) {
    assertThatThrownBy(() -> EmailAddress.of(raw))
        .isInstanceOf(InvalidCredentialsFormatException.class);
  }

  @Test
  void twoHundredFiftyFourCharactersIsTheLimit() {
    String local = "x".repeat(64);
    String atLimit = local + "@" + "d".repeat(254 - 64 - 1 - 4) + ".com";
    assertThat(atLimit).hasSize(254);
    assertThat(EmailAddress.of(atLimit).value()).isEqualTo(atLimit);
    assertThatThrownBy(() -> EmailAddress.of("y" + atLimit))
        .isInstanceOf(InvalidCredentialsFormatException.class)
        .hasMessageContaining("254");
  }

  @Test
  void normaliseNeverThrows() {
    assertThat(EmailAddress.normalise(null)).isEmpty();
    assertThat(EmailAddress.normalise(" Not An Email ")).isEqualTo("not an email");
  }
}
