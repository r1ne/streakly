package dev.streakly.checkin;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalDate;
import org.hibernate.annotations.Immutable;

/**
 * A habit ticked off on one client-local day. Rows are written and removed with single SQL
 * statements in {@link CheckInRepository}, so the entity itself is read-only.
 */
@Entity
@Immutable
@Table(name = "check_ins")
public class CheckIn {

  @Id private Long id;

  @Column(name = "habit_id", nullable = false)
  private Long habitId;

  @Column(nullable = false)
  private LocalDate day;

  @Column(name = "created_at", nullable = false, insertable = false, updatable = false)
  private Instant createdAt;

  protected CheckIn() {} // for JPA

  public Long getId() {
    return id;
  }

  public Long getHabitId() {
    return habitId;
  }

  public LocalDate getDay() {
    return day;
  }

  public Instant getCreatedAt() {
    return createdAt;
  }
}
