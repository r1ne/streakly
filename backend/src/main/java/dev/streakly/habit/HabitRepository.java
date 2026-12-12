package dev.streakly.habit;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface HabitRepository extends JpaRepository<Habit, Long> {

  /** One account's habits, oldest first; id breaks ties within the same microsecond. */
  List<Habit> findAllByAccountIdOrderByCreatedAtAscIdAsc(long accountId);

  /** Empty for another account's habit too, so its existence is never revealed. */
  Optional<Habit> findByIdAndAccountId(long id, long accountId);

  boolean existsByIdAndAccountId(long id, long accountId);
}
