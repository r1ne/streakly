package dev.streakly.account;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class AccountService implements UserDetailsService {

  private final AccountRepository accounts;
  private final PasswordEncoder passwordEncoder;

  public AccountService(AccountRepository accounts, PasswordEncoder passwordEncoder) {
    this.accounts = accounts;
    this.passwordEncoder = passwordEncoder;
  }

  /** Creates an account; the password is stored only as a bcrypt hash. */
  public AccountUser register(String rawEmail, String password) {
    EmailAddress email = EmailAddress.of(rawEmail);
    PasswordRule.check(password);
    if (accounts.existsByEmail(email.value())) {
      throw new EmailTakenException();
    }
    try {
      Account account = accounts.saveAndFlush(new Account(email, passwordEncoder.encode(password)));
      return AccountUser.of(account);
    } catch (DataIntegrityViolationException raceWithAnotherSignUp) {
      throw new EmailTakenException();
    }
  }

  /** Used by login. The provider turns "not found" into the same error as a wrong password. */
  @Override
  @Transactional(readOnly = true)
  public AccountUser loadUserByUsername(String rawEmail) {
    return accounts
        .findByEmail(EmailAddress.normalise(rawEmail))
        .map(AccountUser::of)
        .orElseThrow(() -> new UsernameNotFoundException("No account for this email."));
  }
}
