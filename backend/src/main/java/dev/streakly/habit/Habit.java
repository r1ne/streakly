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

  @Column(nullable = false, length = HabitName.MAX_LENGTH)
  private String name;

  @Column(name = "created_at", nullable = false, updatable = false)
  private Instant createdAt;

  protected Habit() {} // for JPA

  public Habit(HabitName name) {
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

  public String getName() {
    return name;
  }

  public Instant getCreatedAt() {
    return createdAt;
  }
}
