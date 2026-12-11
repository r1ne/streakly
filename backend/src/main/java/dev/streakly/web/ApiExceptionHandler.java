package dev.streakly.web;

import dev.streakly.checkin.FutureDayException;
import dev.streakly.habit.HabitNotFoundException;
import dev.streakly.habit.InvalidHabitNameException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/**
 * Every error is an RFC 9457 ProblemDetail. The base class covers Spring's own errors (missing or
 * malformed parameters, unreadable bodies, unknown paths, wrong methods); the handlers below add
 * the domain ones.
 */
@RestControllerAdvice
class ApiExceptionHandler extends ResponseEntityExceptionHandler {

  @ExceptionHandler(InvalidHabitNameException.class)
  ProblemDetail invalidHabitName(InvalidHabitNameException e) {
    return problem(HttpStatus.BAD_REQUEST, "Invalid habit name", e.getMessage());
  }

  @ExceptionHandler(HabitNotFoundException.class)
  ProblemDetail habitNotFound(HabitNotFoundException e) {
    return problem(HttpStatus.NOT_FOUND, "Habit not found", e.getMessage());
  }

  @ExceptionHandler(FutureDayException.class)
  ProblemDetail futureDay(FutureDayException e) {
    return problem(HttpStatus.BAD_REQUEST, "Day is in the future", e.getMessage());
  }

  private static ProblemDetail problem(HttpStatus status, String title, String detail) {
    ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
    problem.setTitle(title);
    return problem;
  }
}
