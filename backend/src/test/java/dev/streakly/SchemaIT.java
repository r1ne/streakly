package dev.streakly;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 * Checks the Flyway schema itself with plain SQL against a real Postgres. The context starting at
 * all also proves Flyway migrated and Hibernate's ddl-auto=validate accepted the schema.
 */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
class SchemaIT {

  private static final LocalDate DAY = LocalDate.of(2026, 12, 10);

  @Autowired JdbcTemplate jdbc;

  private long account;

  @BeforeEach
  void createAccount() {
    account = insertAccount("owner@example.test");
  }

  @AfterEach
  void cleanUp() {
    jdbc.update("delete from accounts"); // habits and check_ins go with them (cascade)
  }

  @Test
  void flywayAppliedEveryMigration() {
    assertThat(
            jdbc.queryForList(
                "select version from flyway_schema_history where success order by installed_rank",
                String.class))
        .containsExactly("1", "2", "3");
  }

  @Test
  void aHabitMustBelongToAnExistingAccount() {
    assertThatThrownBy(() -> jdbc.update("insert into habits (name) values ('Read')"))
        .isInstanceOf(DataIntegrityViolationException.class);
    assertThatThrownBy(() ->
            jdbc.update("insert into habits (name, account_id) values ('Read', ?)", Long.MAX_VALUE))
        .isInstanceOf(DataIntegrityViolationException.class);
  }

  @Test
  void deletingAnAccountDeletesItsHabitsAndCheckInsOnly() {
    long other = insertAccount("other@example.test");
    long mine = insertHabit("Read");
    long theirs =
        jdbc.queryForObject(
            "insert into habits (name, account_id) values ('Run', ?) returning id",
            Long.class,
            other);
    insertCheckIn(mine, DAY);
    insertCheckIn(theirs, DAY);

    jdbc.update("delete from accounts where id = ?", account);

    assertThat(jdbc.queryForObject("select count(*) from habits where id = ?", Integer.class, mine))
        .isZero();
    assertThat(checkInCount(mine)).isZero();
    assertThat(checkInCount(theirs)).isEqualTo(1);
  }

  @Test
  void emailsAreUniqueAndStoredInLowerCase() {
    assertThatThrownBy(() -> insertAccount("owner@example.test"))
        .isInstanceOf(DuplicateKeyException.class);
    assertThatThrownBy(() -> insertAccount("Mixed@Example.test"))
        .isInstanceOf(DataIntegrityViolationException.class);
  }

  @Test
  void aSecondCheckInForTheSameHabitAndDayIsRejected() {
    long habit = insertHabit("Read");
    insertCheckIn(habit, DAY);

    assertThatThrownBy(() -> insertCheckIn(habit, DAY)).isInstanceOf(DuplicateKeyException.class);
    assertThat(checkInCount(habit)).isEqualTo(1);
  }

  @Test
  void theSameHabitCanBeCheckedInOnDifferentDaysAndDifferentHabitsOnTheSameDay() {
    long read = insertHabit("Read");
    long run = insertHabit("Run");

    insertCheckIn(read, DAY);
    insertCheckIn(read, DAY.plusDays(1));
    insertCheckIn(run, DAY);

    assertThat(checkInCount(read)).isEqualTo(2);
    assertThat(checkInCount(run)).isEqualTo(1);
  }

  @Test
  void deletingAHabitDeletesOnlyItsCheckIns() {
    long read = insertHabit("Read");
    long run = insertHabit("Run");
    insertCheckIn(read, DAY);
    insertCheckIn(read, DAY.plusDays(1));
    insertCheckIn(run, DAY);

    jdbc.update("delete from habits where id = ?", read);

    assertThat(checkInCount(read)).isZero();
    assertThat(checkInCount(run)).isEqualTo(1);
  }

  @Test
  void aCheckInForAMissingHabitIsRejected() {
    assertThatThrownBy(() -> insertCheckIn(Long.MAX_VALUE, DAY))
        .isInstanceOf(DataIntegrityViolationException.class);
  }

  @Test
  void habitNamesAreLimitedTo60CharactersAndCreatedAtIsFilledIn() {
    long habit = insertHabit("x".repeat(60));
    assertThat(
            jdbc.queryForObject(
                "select created_at is not null from habits where id = ?", Boolean.class, habit))
        .isTrue();

    assertThatThrownBy(() -> insertHabit("x".repeat(61)))
        .isInstanceOf(DataIntegrityViolationException.class);
  }

  private long insertAccount(String email) {
    return jdbc.queryForObject(
        "insert into accounts (email, password_hash) values (?, '{bcrypt}x') returning id",
        Long.class,
        email);
  }

  private long insertHabit(String name) {
    return jdbc.queryForObject(
        "insert into habits (name, account_id) values (?, ?) returning id",
        Long.class,
        name,
        account);
  }

  private void insertCheckIn(long habitId, LocalDate day) {
    jdbc.update("insert into check_ins (habit_id, day) values (?, ?)", habitId, day);
  }

  private int checkInCount(long habitId) {
    return jdbc.queryForObject(
        "select count(*) from check_ins where habit_id = ?", Integer.class, habitId);
  }
}
