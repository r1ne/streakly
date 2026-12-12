package dev.streakly.account;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Sign up, log in, log out and "who am I". A login is an HTTP session (stored in Postgres by Spring
 * Session) whose id travels in the HttpOnly SESSION cookie.
 */
@RestController
@RequestMapping("/api/auth")
class AuthController {

  record Credentials(String email, String password) {}

  record AccountResponse(long id, String email) {
    static AccountResponse from(AccountUser user) {
      return new AccountResponse(user.id(), user.email());
    }
  }

  private final AccountService accounts;
  private final AuthenticationManager authenticationManager;
  private final SecurityContextRepository securityContextRepository;

  AuthController(
      AccountService accounts,
      AuthenticationManager authenticationManager,
      SecurityContextRepository securityContextRepository) {
    this.accounts = accounts;
    this.authenticationManager = authenticationManager;
    this.securityContextRepository = securityContextRepository;
  }

  /** Creates the account and logs it in. */
  @PostMapping("/register")
  ResponseEntity<AccountResponse> register(
      @RequestBody Credentials credentials,
      HttpServletRequest request,
      HttpServletResponse response) {
    AccountUser user = accounts.register(credentials.email(), credentials.password());
    startSession(
        UsernamePasswordAuthenticationToken.authenticated(user, null, user.getAuthorities()),
        request,
        response);
    return ResponseEntity.status(HttpStatus.CREATED).body(AccountResponse.from(user));
  }

  /** A wrong password and an unknown email fail the same way (BadCredentialsException → 401). */
  @PostMapping("/login")
  AccountResponse login(
      @RequestBody Credentials credentials,
      HttpServletRequest request,
      HttpServletResponse response) {
    Authentication authentication =
        authenticationManager.authenticate(
            UsernamePasswordAuthenticationToken.unauthenticated(
                EmailAddress.normalise(credentials.email()), credentials.password()));
    startSession(authentication, request, response);
    return AccountResponse.from((AccountUser) authentication.getPrincipal());
  }

  /** Ends the session (its row is deleted and the cookie expired). Fine without a session too. */
  @PostMapping("/logout")
  ResponseEntity<Void> logout(
      HttpServletRequest request, HttpServletResponse response, Authentication authentication) {
    new SecurityContextLogoutHandler().logout(request, response, authentication);
    return ResponseEntity.noContent().build();
  }

  @GetMapping("/me")
  AccountResponse me(@AuthenticationPrincipal AccountUser user) {
    return AccountResponse.from(user);
  }

  private void startSession(
      Authentication authentication, HttpServletRequest request, HttpServletResponse response) {
    // Session fixation: a session that existed before login gets a new id.
    if (request.getSession(false) != null) {
      request.changeSessionId();
    }
    SecurityContext context = SecurityContextHolder.createEmptyContext();
    context.setAuthentication(authentication);
    SecurityContextHolder.setContext(context);
    securityContextRepository.saveContext(context, request, response);
  }
}
