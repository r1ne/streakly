package dev.streakly.checkin;

import java.time.LocalDate;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CheckInRepository extends JpaRepository<CheckIn, Long> {

  /**
   * Idempotent tick: one statement, no read first, so two concurrent PUTs for the same day can't
   * fail on the unique (habit_id, day) constraint.
   */
  @Modifying
  @Query(
      value =
          "insert into check_ins (habit_id, day) values (:habitId, :day)"
              + " on conflict (habit_id, day) do nothing",
      nativeQuery = true)
  int insertIfAbsent(@Param("habitId") long habitId, @Param("day") LocalDate day);

  /** Idempotent untick: deleting a day that isn't checked removes nothing. */
  @Modifying
  @Query("delete from CheckIn c where c.habitId = :habitId and c.day = :day")
  int deleteByHabitIdAndDay(@Param("habitId") long habitId, @Param("day") LocalDate day);

  /** Every check-in of one account's habits in one query, for the habit list. */
  @Query(
      "select new dev.streakly.checkin.CheckInDay(c.habitId, c.day) from CheckIn c"
          + " where c.habitId in (select h.id from Habit h where h.accountId = :accountId)")
  List<CheckInDay> findAllDaysForAccount(@Param("accountId") long accountId);
}
