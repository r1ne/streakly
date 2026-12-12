package dev.streakly.account;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AccountRepository extends JpaRepository<Account, Long> {

  /** {@code email} must already be normalised (trimmed, lower case). */
  Optional<Account> findByEmail(String email);

  boolean existsByEmail(String email);
}
