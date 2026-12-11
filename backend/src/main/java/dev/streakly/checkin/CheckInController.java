package dev.streakly.checkin;

import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.format.annotation.DateTimeFormat.ISO;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** {@code day} is the client's local date, YYYY-MM-DD; it is never converted. */
@RestController
@RequestMapping("/api/habits/{habitId}/check-ins/{day}")
class CheckInController {

  private final CheckInService service;

  CheckInController(CheckInService service) {
    this.service = service;
  }

  @PutMapping
  ResponseEntity<Void> checkIn(
      @PathVariable long habitId, @PathVariable @DateTimeFormat(iso = ISO.DATE) LocalDate day) {
    service.checkIn(habitId, day);
    return ResponseEntity.noContent().build();
  }

  @DeleteMapping
  ResponseEntity<Void> undo(
      @PathVariable long habitId, @PathVariable @DateTimeFormat(iso = ISO.DATE) LocalDate day) {
    service.undo(habitId, day);
    return ResponseEntity.noContent().build();
  }
}
