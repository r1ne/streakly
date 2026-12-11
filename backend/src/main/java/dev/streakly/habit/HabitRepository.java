package dev.streakly.habit;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface HabitRepository extends JpaRepository<Habit, Long> {

  /** Oldest first; id breaks ties between habits created in the same microsecond. */
  List<Habit> findAllByOrderByCreatedAtAscIdAsc();
}
