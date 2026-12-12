package dev.streakly.account;

import java.io.Serial;
import java.util.List;
import org.springframework.security.core.userdetails.User;

/**
 * The logged-in principal. It carries the account id so controllers can scope every query to it. It
 * is stored in the session (Java-serialised by Spring Session); the password hash is erased after
 * login.
 */
public class AccountUser extends User {

  @Serial private static final long serialVersionUID = 1L;

  private final long id;

  public AccountUser(long id, String email, String passwordHash) {
    super(email, passwordHash, List.of());
    this.id = id;
  }

  static AccountUser of(Account account) {
    return new AccountUser(account.getId(), account.getEmail(), account.getPasswordHash());
  }

  public long id() {
    return id;
  }

  public String email() {
    return getUsername();
  }

  @Override
  public boolean equals(Object other) {
    return other instanceof AccountUser that && that.id == id && super.equals(other);
  }

  @Override
  public int hashCode() {
    return Long.hashCode(id);
  }
}
