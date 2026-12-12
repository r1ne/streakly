package dev.streakly.account;

import java.util.Locale;
import java.util.regex.Pattern;

/**
 * A sign-up email: trimmed and lower-cased, so "Ann@Example.com " and "ann@example.com" are the
 * same account. The shape check is deliberately loose (something@something.something); the app
 * never sends email, so it can't confirm an address anyway.
 */
public record EmailAddress(String value) {

  public static final int MAX_LENGTH = 254;

  private static final Pattern SHAPE = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

  public EmailAddress {
    if (value == null) {
      throw new InvalidCredentialsFormatException("Email is required.");
    }
    value = normalise(value);
    if (value.isEmpty()) {
      throw new InvalidCredentialsFormatException("Email is required.");
    }
    if (value.length() > MAX_LENGTH) {
      throw new InvalidCredentialsFormatException(
          "Email must be at most " + MAX_LENGTH + " characters.");
    }
    if (!SHAPE.matcher(value).matches()) {
      throw new InvalidCredentialsFormatException("Enter a valid email address.");
    }
  }

  public static EmailAddress of(String raw) {
    return new EmailAddress(raw);
  }

  /** The lookup form of any input, valid or not: used for login, which never says why it failed. */
  public static String normalise(String raw) {
    return raw == null ? "" : raw.strip().toLowerCase(Locale.ROOT);
  }
}
