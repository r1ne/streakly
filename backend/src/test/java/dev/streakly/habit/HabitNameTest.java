package dev.streakly.habit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

/** The name rule on its own: no Spring, no database. */
class HabitNameTest {

  @Test
  void surroundingWhitespaceIsRemoved() {
    assertThat(HabitName.of("  Read  ").value()).isEqualTo("Read");
    assertThat(HabitName.of("\tDrink water\n").value()).isEqualTo("Drink water");
  }

  @Test
  void innerWhitespaceIsKept() {
    assertThat(HabitName.of("Walk  the dog").value()).isEqualTo("Walk  the dog");
  }

  @ParameterizedTest
  @NullSource
  @ValueSource(strings = {"", " ", "   ", "\t\n"})
  void missingOrBlankNamesAreRejected(String raw) {
    assertThatThrownBy(() -> HabitName.of(raw)).isInstanceOf(InvalidHabitNameException.class);
  }

  @Test
  void sixtyCharactersIsTheLimit() {
    assertThat(HabitName.of("x".repeat(60)).value()).hasSize(60);
    assertThatThrownBy(() -> HabitName.of("x".repeat(61)))
        .isInstanceOf(InvalidHabitNameException.class)
        .hasMessageContaining("60");
  }

  @Test
  void lengthIsCheckedAfterTrimming() {
    assertThat(HabitName.of("   " + "x".repeat(60) + "   ").value()).isEqualTo("x".repeat(60));
  }

  @Test
  void lengthCountsCharactersNotUtf16Units() {
    String sixtyEmoji = "🏃".repeat(60); // 60 x runner emoji, 120 UTF-16 units
    assertThat(HabitName.of(sixtyEmoji).value()).isEqualTo(sixtyEmoji);
    assertThatThrownBy(() -> HabitName.of(sixtyEmoji + "x"))
        .isInstanceOf(InvalidHabitNameException.class);
  }
}
