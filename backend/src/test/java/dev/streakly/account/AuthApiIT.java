package dev.streakly.account;

import static org.assertj.core.api.Assertions.assertThat;

import com.jayway.jsonpath.JsonPath;
import dev.streakly.TestcontainersConfiguration;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpResponse;
import java.net.http.HttpResponse.BodyHandlers;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 * Sign up, log in, log out and "me" over real HTTP, so the SESSION cookie, its attributes and the
 * Postgres-backed session store are all exercised. The client keeps no state but the cookie value.
 */
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
@Import(TestcontainersConfiguration.class)
class AuthApiIT {

  private static final String PASSWORD = "correct horse battery";

  @LocalServerPort int port;
  @Autowired JdbcTemplate jdbc;

  private final HttpClient http = HttpClient.newHttpClient();

  @AfterEach
  void cleanUp() {
    jdbc.update("delete from accounts");
    jdbc.update("delete from spring_session");
  }

  // ---- register ----

  @Test
  void registerCreatesTheAccountAndLogsItIn() throws Exception {
    HttpResponse<String> response = register(" Ann@Example.test ", PASSWORD);

    assertThat(response.statusCode()).isEqualTo(201);
    assertThat((String) JsonPath.read(response.body(), "$.email")).isEqualTo("ann@example.test");
    assertThat((Number) JsonPath.read(response.body(), "$.id")).isNotNull();

    HttpResponse<String> me = get("/api/auth/me", sessionCookie(response));
    assertThat(me.statusCode()).isEqualTo(200);
    assertThat((String) JsonPath.read(me.body(), "$.email")).isEqualTo("ann@example.test");
  }

  @Test
  void theSessionCookieIsHttpOnlySameSiteLaxAndLastsThirtyDays() throws Exception {
    String setCookie = setCookie(register("ann@example.test", PASSWORD));

    assertThat(setCookie).startsWith("SESSION=");
    assertThat(setCookie).containsIgnoringCase("HttpOnly");
    assertThat(setCookie).containsIgnoringCase("SameSite=Lax");
    assertThat(setCookie).contains("Path=/");
    assertThat(setCookie).contains("Max-Age=2592000");
    assertThat(setCookie).doesNotContainIgnoringCase("Domain=");
    // Plain HTTP here; behind Cloud Run's HTTPS the cookie is also Secure (checked after deploy).
    assertThat(setCookie).doesNotContainIgnoringCase("Secure");
  }

  @Test
  void theCookieIsSecureWhenTheProxySaysTheRequestWasHttps() throws Exception {
    HttpResponse<String> response =
        http.send(
            HttpRequest.newBuilder(uri("/api/auth/register"))
                .header("Content-Type", "application/json")
                .header("X-Forwarded-Proto", "https")
                .POST(BodyPublishers.ofString(credentials("ann@example.test", PASSWORD)))
                .build(),
            BodyHandlers.ofString());

    assertThat(response.statusCode()).isEqualTo(201);
    assertThat(setCookie(response)).containsIgnoringCase("Secure");
  }

  @Test
  void thePasswordIsStoredOnlyAsABcryptHash() throws Exception {
    register("ann@example.test", PASSWORD);

    String hash =
        jdbc.queryForObject(
            "select password_hash from accounts where email = 'ann@example.test'", String.class);
    assertThat(hash).startsWith("{bcrypt}$2").doesNotContain(PASSWORD);
  }

  @Test
  void theSessionLivesInPostgres() throws Exception {
    register("ann@example.test", PASSWORD);

    assertThat(
            jdbc.queryForObject(
                "select max_inactive_interval from spring_session"
                    + " where principal_name = 'ann@example.test'",
                Integer.class))
        .isEqualTo(30 * 24 * 60 * 60);
  }

  @Test
  void aSecondSignUpWithTheSameEmailIsA409WhateverTheCase() throws Exception {
    register("ann@example.test", PASSWORD);

    HttpResponse<String> again = register("ANN@example.test", "another password");

    assertThat(again.statusCode()).isEqualTo(409);
    assertThat(again.headers().firstValue("Content-Type"))
        .hasValueSatisfying(type -> assertThat(type).contains("application/problem+json"));
    assertThat(again.headers().firstValue("Set-Cookie")).isEmpty();
    assertThat(jdbc.queryForObject("select count(*) from accounts", Integer.class)).isEqualTo(1);
  }

  @Test
  void invalidSignUpDetailsAre400WithAReason() throws Exception {
    HttpResponse<String> badEmail = register("not-an-email", PASSWORD);
    HttpResponse<String> shortPassword = register("ann@example.test", "short");
    HttpResponse<String> nothing = post("/api/auth/register", "{}", null);

    assertThat(badEmail.statusCode()).isEqualTo(400);
    assertThat((String) JsonPath.read(badEmail.body(), "$.detail")).contains("valid email");
    assertThat(shortPassword.statusCode()).isEqualTo(400);
    assertThat((String) JsonPath.read(shortPassword.body(), "$.detail")).contains("8");
    assertThat(nothing.statusCode()).isEqualTo(400);
    assertThat(jdbc.queryForObject("select count(*) from accounts", Integer.class)).isZero();
  }

  // ---- login ----

  @Test
  void loginWithTheRightPasswordStartsASession() throws Exception {
    register("ann@example.test", PASSWORD);

    HttpResponse<String> login = login("  ANN@example.test", PASSWORD);

    assertThat(login.statusCode()).isEqualTo(200);
    assertThat((String) JsonPath.read(login.body(), "$.email")).isEqualTo("ann@example.test");
    assertThat(get("/api/auth/me", sessionCookie(login)).statusCode()).isEqualTo(200);
  }

  @Test
  void aWrongPasswordAndAnUnknownEmailFailTheSameWay() throws Exception {
    register("ann@example.test", PASSWORD);

    HttpResponse<String> wrongPassword = login("ann@example.test", "wrong password");
    HttpResponse<String> unknownEmail = login("bob@example.test", PASSWORD);

    for (HttpResponse<String> failed : List.of(wrongPassword, unknownEmail)) {
      assertThat(failed.statusCode()).isEqualTo(401);
      assertThat((String) JsonPath.read(failed.body(), "$.detail"))
          .isEqualTo("Email or password is incorrect.");
      assertThat(failed.headers().firstValue("Set-Cookie")).isEmpty();
    }
  }

  @Test
  void loginGivesANewSessionIdEvenWithAnExistingSession() throws Exception {
    String first = sessionCookie(register("ann@example.test", PASSWORD));

    String second = sessionCookie(login("ann@example.test", PASSWORD, first));

    assertThat(second).isNotEqualTo(first);
    assertThat(get("/api/auth/me", first).statusCode()).isEqualTo(401);
    assertThat(get("/api/auth/me", second).statusCode()).isEqualTo(200);
  }

  // ---- me and logout ----

  @Test
  void meWithoutASessionIsA401ProblemDetail() throws Exception {
    HttpResponse<String> me = get("/api/auth/me", null);
    HttpResponse<String> bogus = get("/api/auth/me", "SESSION=bm90LWEtc2Vzc2lvbg");

    for (HttpResponse<String> response : List.of(me, bogus)) {
      assertThat(response.statusCode()).isEqualTo(401);
      assertThat(response.headers().firstValue("Content-Type"))
          .hasValueSatisfying(type -> assertThat(type).contains("application/problem+json"));
      assertThat((String) JsonPath.read(response.body(), "$.title")).isEqualTo("Not logged in");
    }
  }

  @Test
  void logoutEndsTheSessionAndExpiresTheCookie() throws Exception {
    String cookie = sessionCookie(register("ann@example.test", PASSWORD));

    HttpResponse<String> logout = post("/api/auth/logout", "", cookie);

    assertThat(logout.statusCode()).isEqualTo(204);
    assertThat(setCookie(logout)).startsWith("SESSION=;").contains("Max-Age=0");
    assertThat(get("/api/auth/me", cookie).statusCode()).isEqualTo(401);
    assertThat(jdbc.queryForObject("select count(*) from spring_session", Integer.class)).isZero();
  }

  @Test
  void logoutWithoutASessionIsFine() throws Exception {
    assertThat(post("/api/auth/logout", "", null).statusCode()).isEqualTo(204);
  }

  @Test
  void healthStaysPublic() throws Exception {
    assertThat(get("/actuator/health", null).statusCode()).isEqualTo(200);
  }

  // ---- helpers ----

  private HttpResponse<String> register(String email, String password) throws Exception {
    return post("/api/auth/register", credentials(email, password), null);
  }

  private HttpResponse<String> login(String email, String password) throws Exception {
    return login(email, password, null);
  }

  private HttpResponse<String> login(String email, String password, String cookie)
      throws Exception {
    return post("/api/auth/login", credentials(email, password), cookie);
  }

  private static String credentials(String email, String password) {
    return "{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}";
  }

  private HttpResponse<String> post(String path, String json, String cookie) throws Exception {
    HttpRequest.Builder request =
        HttpRequest.newBuilder(uri(path))
            .header("Content-Type", "application/json")
            .POST(BodyPublishers.ofString(json));
    if (cookie != null) {
      request.header("Cookie", cookie);
    }
    return http.send(request.build(), BodyHandlers.ofString());
  }

  private HttpResponse<String> get(String path, String cookie) throws Exception {
    HttpRequest.Builder request = HttpRequest.newBuilder(uri(path));
    if (cookie != null) {
      request.header("Cookie", cookie);
    }
    return http.send(request.build(), BodyHandlers.ofString());
  }

  private URI uri(String path) {
    return URI.create("http://localhost:" + port + path);
  }

  private static String setCookie(HttpResponse<?> response) {
    return response.headers().firstValue("Set-Cookie").orElseThrow();
  }

  /** The "SESSION=..." pair to send back. */
  private static String sessionCookie(HttpResponse<?> response) {
    return setCookie(response).split(";", 2)[0];
  }
}
