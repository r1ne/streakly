package dev.streakly.habit;

import dev.streakly.account.AccountUser;
import dev.streakly.habit.HabitDtos.HabitRequest;
import dev.streakly.habit.HabitDtos.HabitResponse;
import dev.streakly.habit.HabitDtos.HabitSummary;
import java.net.URI;
import java.time.LocalDate;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.format.annotation.DateTimeFormat.ISO;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/habits")
class HabitController {

  private final HabitService service;

  HabitController(HabitService service) {
    this.service = service;
  }

  @PostMapping
  ResponseEntity<HabitResponse> create(
      @AuthenticationPrincipal AccountUser user, @RequestBody HabitRequest request) {
    Habit habit = service.create(user.id(), request.name());
    return ResponseEntity.created(URI.create("/api/habits/" + habit.getId()))
        .body(HabitResponse.from(habit));
  }

  /** {@code today} is the client's local date, YYYY-MM-DD; it is never converted. */
  @GetMapping
  List<HabitSummary> list(
      @AuthenticationPrincipal AccountUser user,
      @RequestParam @DateTimeFormat(iso = ISO.DATE) LocalDate today) {
    return service.list(user.id(), today);
  }

  @PatchMapping("/{id}")
  HabitResponse rename(
      @AuthenticationPrincipal AccountUser user,
      @PathVariable long id,
      @RequestBody HabitRequest request) {
    return HabitResponse.from(service.rename(user.id(), id, request.name()));
  }

  @DeleteMapping("/{id}")
  ResponseEntity<Void> delete(@AuthenticationPrincipal AccountUser user, @PathVariable long id) {
    service.delete(user.id(), id);
    return ResponseEntity.noContent().build();
  }
}
