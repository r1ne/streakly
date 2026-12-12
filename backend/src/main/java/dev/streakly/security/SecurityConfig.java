package dev.streakly.security;

import dev.streakly.account.AccountService;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.web.servlet.HandlerExceptionResolver;

/**
 * Who may call what. Everything under /api needs a logged-in session except signing up, logging in
 * and logging out; health stays public for Cloud Run and the smoke test.
 *
 * <p>CSRF protection is off on purpose: the session cookie is SameSite=Lax, so browsers don't send
 * it on cross-site POST/PUT/PATCH/DELETE; the browser only ever talks to the Nuxt server on its own
 * origin (no CORS is configured anywhere); and every state change is a non-GET request.
 */
@Configuration
class SecurityConfig {

  @Bean
  SecurityFilterChain securityFilterChain(
      HttpSecurity http,
      SecurityContextRepository securityContextRepository,
      @Qualifier("handlerExceptionResolver") HandlerExceptionResolver exceptionResolver)
      throws Exception {
    return http.authorizeHttpRequests(requests ->
            requests
                .requestMatchers("/actuator/health", "/actuator/health/**", "/error")
                .permitAll()
                .requestMatchers(
                    HttpMethod.POST, "/api/auth/register", "/api/auth/login", "/api/auth/logout")
                .permitAll()
                .anyRequest()
                .authenticated())
        .securityContext(context -> context.securityContextRepository(securityContextRepository))
        // A missing or expired session is a 401 ProblemDetail from ApiExceptionHandler, not a
        // redirect to a login page.
        .exceptionHandling(exceptions ->
            exceptions.authenticationEntryPoint((request, response, e) ->
                exceptionResolver.resolveException(request, response, null, e)))
        .csrf(AbstractHttpConfigurer::disable)
        .formLogin(AbstractHttpConfigurer::disable)
        .httpBasic(AbstractHttpConfigurer::disable)
        .logout(AbstractHttpConfigurer::disable) // AuthController handles /api/auth/logout
        .requestCache(AbstractHttpConfigurer::disable)
        .build();
  }

  @Bean
  SecurityContextRepository securityContextRepository() {
    return new HttpSessionSecurityContextRepository();
  }

  /** bcrypt, with the {bcrypt} prefix so the algorithm can change later without a migration. */
  @Bean
  PasswordEncoder passwordEncoder() {
    return PasswordEncoderFactories.createDelegatingPasswordEncoder();
  }

  /** Checks email + password against the accounts table. Unknown emails fail like wrong ones. */
  @Bean
  AuthenticationManager authenticationManager(
      AccountService accounts, PasswordEncoder passwordEncoder) {
    DaoAuthenticationProvider provider = new DaoAuthenticationProvider(accounts);
    provider.setPasswordEncoder(passwordEncoder);
    return new ProviderManager(provider);
  }
}
