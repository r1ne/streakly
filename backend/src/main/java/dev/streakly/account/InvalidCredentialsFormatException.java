package dev.streakly.account;

/** A sign-up email or password that breaks the rules; answered with 400. */
public class InvalidCredentialsFormatException extends RuntimeException {

  public InvalidCredentialsFormatException(String message) {
    super(message);
  }
}
