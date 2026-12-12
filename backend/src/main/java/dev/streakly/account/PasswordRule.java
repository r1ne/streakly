package dev.streakly.account;

import java.nio.charset.StandardCharsets;

/**
 * Sign-up password rule: at least 8 characters, at most 72 bytes in UTF-8 (bcrypt ignores anything
 * beyond 72 bytes, so a longer password would silently be cut). No composition rules, following
 * NIST SP 800-63B. The password is never trimmed.
 */
public final class PasswordRule {

  public static final int MIN_LENGTH = 8;
  public static final int MAX_BYTES = 72;

  private PasswordRule() {}

  public static void check(String password) {
    if (password == null || password.isEmpty()) {
      throw new InvalidCredentialsFormatException("Password is required.");
    }
    if (password.codePointCount(0, password.length()) < MIN_LENGTH) {
      throw new InvalidCredentialsFormatException(
          "Password must be at least " + MIN_LENGTH + " characters.");
    }
    if (password.getBytes(StandardCharsets.UTF_8).length > MAX_BYTES) {
      throw new InvalidCredentialsFormatException("Password is too long (at most 72 characters).");
    }
  }
}
