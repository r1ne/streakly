package dev.streakly.habit;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

@Entity
@Table(name = "habits")
public class Habit {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  /** The owning account; a habit never changes hands. */
  @Column(name = "account_id", nullable = false, updatable = false)
  private Long accountId;

  @Column(nullable = false, length = HabitName.MAX_LENGTH)
  private String name;

  @Column(name = "created_at", nullable = false, updatable = false)
  private Instant createdAt;

  protected Habit() {} // for JPA

  public Habit(long accountId, HabitName name) {
    this.accountId = accountId;
    this.name = name.value();
    // Postgres stores microseconds; truncating here keeps the POST response equal to later reads.
    this.createdAt = Instant.now().truncatedTo(ChronoUnit.MICROS);
  }

  public void rename(HabitName newName) {
    this.name = newName.value();
  }

  public Long getId() {
    return id;
  }

  public Long getAccountId() {
    return accountId;
  }

  public String getName() {
    return name;
  }

  public Instant getCreatedAt() {
    return createdAt;
  }
}
