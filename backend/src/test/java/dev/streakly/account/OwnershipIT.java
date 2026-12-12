package dev.streakly.account;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import dev.streakly.TestAccounts;
import dev.streakly.TestcontainersConfiguration;
import java.util.stream.Stream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

/** Each account sees and changes only its own habits; nobody gets in without a session. */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
class OwnershipIT {

  private static final String TODAY = "2026-12-10";

  @Autowired WebApplicationContext context;
  @Autowired AccountService accounts;
  @Autowired JdbcTemplate jdbc;

  MockMvc ann;
  MockMvc bob;
  MockMvc anonymous;

  @BeforeEach
  void twoAccounts() {
    ann = TestAccounts.mvcAs(context, TestAccounts.create(accounts, "ann@example.test"));
    bob = TestAccounts.mvcAs(context, TestAccounts.create(accounts, "bob@example.test"));
    anonymous = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
  }

  @AfterEach
  void cleanUp() {
    jdbc.update("delete from accounts");
  }

  @Test
  void eachAccountListsOnlyItsOwnHabits() throws Exception {
    create(ann, "Ann reads");
    create(bob, "Bob runs");

    ann.perform(list())
        .andExpect(jsonPath("$", hasSize(1)))
        .andExpect(jsonPath("$[0].name").value("Ann reads"));
    bob.perform(list())
        .andExpect(jsonPath("$", hasSize(1)))
        .andExpect(jsonPath("$[0].name").value("Bob runs"));
  }

  @Test
  void anotherAccountsHabitIsNotFoundForEveryChange() throws Exception {
    long annsHabit = create(ann, "Ann reads");
    ann.perform(put("/api/habits/{id}/check-ins/{day}", annsHabit, TODAY))
        .andExpect(status().isNoContent());

    bob.perform(
            patch("/api/habits/{id}", annsHabit)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"Mine now\"}"))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.title").value("Habit not found"));
    bob.perform(put("/api/habits/{id}/check-ins/{day}", annsHabit, "2026-12-09"))
        .andExpect(status().isNotFound());
    bob.perform(delete("/api/habits/{id}/check-ins/{day}", annsHabit, TODAY))
        .andExpect(status().isNotFound());
    bob.perform(delete("/api/habits/{id}", annsHabit)).andExpect(status().isNotFound());

    // Ann's habit and check-ins are untouched.
    ann.perform(list())
        .andExpect(jsonPath("$[0].name").value("Ann reads"))
        .andExpect(jsonPath("$[0].currentStreak").value(1))
        .andExpect(jsonPath("$[0].last7Days[5].done").value(false));
  }

  static Stream<MockHttpServletRequestBuilder> everyHabitEndpoint() {
    return Stream.of(
        get("/api/habits").param("today", TODAY),
        post("/api/habits").contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Read\"}"),
        patch("/api/habits/1").contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"R\"}"),
        delete("/api/habits/1"),
        put("/api/habits/1/check-ins/" + TODAY),
        delete("/api/habits/1/check-ins/" + TODAY),
        get("/api/auth/me"));
  }

  @ParameterizedTest
  @MethodSource("everyHabitEndpoint")
  void withoutASessionEveryHabitEndpointIsA401ProblemDetail(MockHttpServletRequestBuilder request)
      throws Exception {
    anonymous
        .perform(request)
        .andExpect(status().isUnauthorized())
        .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
        .andExpect(jsonPath("$.status").value(401))
        .andExpect(jsonPath("$.title").value("Not logged in"));
  }

  @Test
  void anonymousCannotCreateHabits() throws Exception {
    anonymous.perform(
        post("/api/habits").contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Read\"}"));
    ann.perform(list()).andExpect(jsonPath("$", hasSize(0)));
    bob.perform(list()).andExpect(jsonPath("$", hasSize(0)));
  }

  private static MockHttpServletRequestBuilder list() {
    return get("/api/habits").param("today", TODAY);
  }

  private static long create(MockMvc as, String name) throws Exception {
    String body =
        as.perform(
                post("/api/habits")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"name\":\"" + name + "\"}"))
            .andExpect(status().isCreated())
            .andReturn()
            .getResponse()
            .getContentAsString();
    return ((Number) JsonPath.read(body, "$.id")).longValue();
  }
}
