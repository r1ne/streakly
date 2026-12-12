package dev.streakly;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import dev.streakly.account.AccountService;
import dev.streakly.account.AccountUser;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

/** Accounts for the API tests, and MockMvc clients that act as one of them. */
public final class TestAccounts {

  public static final String PASSWORD = "correct horse battery";

  private TestAccounts() {}

  public static AccountUser create(AccountService accounts, String email) {
    return accounts.register(email, PASSWORD);
  }

  /** Runs the request as {@code user}, through the real security filter chain. */
  public static RequestPostProcessor as(AccountUser user) {
    return authentication(
        UsernamePasswordAuthenticationToken.authenticated(user, null, user.getAuthorities()));
  }

  /** A MockMvc whose every request is made as {@code user}. */
  public static MockMvc mvcAs(WebApplicationContext context, AccountUser user) {
    return MockMvcBuilders.webAppContextSetup(context)
        .apply(springSecurity())
        .defaultRequest(get("/").with(as(user)))
        .build();
  }
}
