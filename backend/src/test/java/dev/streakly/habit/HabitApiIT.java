package dev.streakly.habit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.endsWith;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.isA;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import dev.streakly.TestAccounts;
import dev.streakly.TestcontainersConfiguration;
import dev.streakly.account.AccountService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.web.context.WebApplicationContext;

/** Every habits endpoint through the full Spring MVC stack against a real Postgres. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class HabitApiIT {

  private static final String TODAY = "2026-12-10";
  private static final MediaType PROBLEM = MediaType.APPLICATION_PROBLEM_JSON;

  @Autowired WebApplicationContext context;
  @Autowired AccountService accounts;
  MockMvc mvc;
  @Autowired JdbcTemplate jdbc;

  @BeforeEach
  void logInAsANewAccount() {
    mvc = TestAccounts.mvcAs(context, TestAccounts.create(accounts, "owner@example.test"));
  }

  @AfterEach
  void cleanUp() {
    jdbc.update("delete from accounts"); // habits and check-ins go with them
  }

  // ---- POST /api/habits ----

  @Test
  void createReturns201WithIdNameCreatedAtAndLocation() throws Exception {
    create("Read")
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.id").isNumber())
        .andExpect(jsonPath("$.name").value("Read"))
        .andExpect(jsonPath("$.createdAt", isA(String.class)))
        .andExpect(header().string("Location", containsString("/api/habits/")));
  }

  @Test
  void createTrimsTheNameBeforeSaving() throws Exception {
    create("  Read  ").andExpect(status().isCreated()).andExpect(jsonPath("$.name").value("Read"));

    list().andExpect(jsonPath("$[0].name").value("Read"));
    assertThat(jdbc.queryForObject("select name from habits", String.class)).isEqualTo("Read");
  }

  @Test
  void createAcceptsExactlySixtyCharacters() throws Exception {
    create("x".repeat(60)).andExpect(status().isCreated());
  }

  @ParameterizedTest
  @ValueSource(strings = {"{\"name\":\"\"}", "{\"name\":\"   \"}", "{}", "{\"name\":null}"})
  void createRejectsMissingOrBlankNamesWithProblemDetail(String body) throws Exception {
    postJson("/api/habits", body)
        .andExpect(status().isBadRequest())
        .andExpect(content().contentTypeCompatibleWith(PROBLEM))
        .andExpect(jsonPath("$.status").value(400))
        .andExpect(jsonPath("$.title").value("Invalid habit name"));
    assertNoHabitsStored();
  }

  @Test
  void createRejectsSixtyOneCharactersWithProblemDetail() throws Exception {
    create("x".repeat(61))
        .andExpect(status().isBadRequest())
        .andExpect(content().contentTypeCompatibleWith(PROBLEM))
        .andExpect(jsonPath("$.detail", containsString("60")));
    assertNoHabitsStored();
  }

  @Test
  void createRejectsMalformedJsonWithProblemDetail() throws Exception {
    postJson("/api/habits", "{\"name\":")
        .andExpect(status().isBadRequest())
        .andExpect(content().contentTypeCompatibleWith(PROBLEM));
  }

  // ---- GET /api/habits?today= ----

  @Test
  void listReturnsHabitsOldestFirstWithEmptyStreaks() throws Exception {
    long first = idOf(create("First"));
    long second = idOf(create("Second"));
    long third = idOf(create("Third"));

    list()
        .andExpect(status().isOk())
        .andExpect(jsonPath("$", hasSize(3)))
        .andExpect(jsonPath("$[0].id").value(first))
        .andExpect(jsonPath("$[1].id").value(second))
        .andExpect(jsonPath("$[2].id").value(third))
        .andExpect(jsonPath("$[0].name").value("First"))
        .andExpect(jsonPath("$[0].createdAt", isA(String.class)))
        .andExpect(jsonPath("$[0].currentStreak").value(0))
        .andExpect(jsonPath("$[0].longestStreak").value(0));
  }

  @Test
  void listGivesTheSevenDaysEndingTodayOldestFirst() throws Exception {
    create("Read");

    list()
        .andExpect(jsonPath("$[0].last7Days", hasSize(7)))
        .andExpect(jsonPath("$[0].last7Days[0].day").value("2026-12-04"))
        .andExpect(jsonPath("$[0].last7Days[6].day").value(TODAY))
        .andExpect(jsonPath("$[0].last7Days[*].done", everyItem(is(false))));
  }

  @Test
  void listIsEmptyWithoutHabits() throws Exception {
    list().andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(0)));
  }

  @Test
  void listRequiresToday() throws Exception {
    mvc.perform(get("/api/habits"))
        .andExpect(status().isBadRequest())
        .andExpect(content().contentTypeCompatibleWith(PROBLEM))
        .andExpect(jsonPath("$.detail", containsString("today")));
  }

  @ParameterizedTest
  @ValueSource(strings = {"2026-13-01", "yesterday", "10/12/2026", "2026-12-10T00:00:00Z", ""})
  void listRejectsAMalformedToday(String today) throws Exception {
    mvc.perform(get("/api/habits").param("today", today))
        .andExpect(status().isBadRequest())
        .andExpect(content().contentTypeCompatibleWith(PROBLEM));
  }

  // ---- PATCH /api/habits/{id} ----

  @Test
  void renameReturns200WithTheTrimmedName() throws Exception {
    long id = idOf(create("Read"));

    patchJson("/api/habits/" + id, "{\"name\":\"  Read 20 pages \"}")
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.id").value(id))
        .andExpect(jsonPath("$.name").value("Read 20 pages"));
    list().andExpect(jsonPath("$[0].name").value("Read 20 pages"));
  }

  @Test
  void renameRejectsAnInvalidName() throws Exception {
    long id = idOf(create("Read"));

    patchJson("/api/habits/" + id, "{\"name\":\"  \"}")
        .andExpect(status().isBadRequest())
        .andExpect(content().contentTypeCompatibleWith(PROBLEM));
    patchJson("/api/habits/" + id, "{\"name\":\"" + "x".repeat(61) + "\"}")
        .andExpect(status().isBadRequest());
    list().andExpect(jsonPath("$[0].name").value("Read"));
  }

  @Test
  void renameOfAnUnknownHabitReturns404() throws Exception {
    patchJson("/api/habits/999999", "{\"name\":\"Read\"}")
        .andExpect(status().isNotFound())
        .andExpect(content().contentTypeCompatibleWith(PROBLEM))
        .andExpect(jsonPath("$.status").value(404))
        .andExpect(jsonPath("$.title").value("Habit not found"));
  }

  // ---- DELETE /api/habits/{id} ----

  @Test
  void deleteReturns204AndRemovesTheHabit() throws Exception {
    long keep = idOf(create("Keep"));
    long gone = idOf(create("Gone"));

    mvc.perform(delete("/api/habits/" + gone)).andExpect(status().isNoContent());

    list().andExpect(jsonPath("$", hasSize(1))).andExpect(jsonPath("$[0].id").value(keep));
  }

  @Test
  void deleteOfAnUnknownHabitReturns404() throws Exception {
    mvc.perform(delete("/api/habits/999999"))
        .andExpect(status().isNotFound())
        .andExpect(content().contentTypeCompatibleWith(PROBLEM));
  }

  // ---- errors outside the habits endpoints ----

  @Test
  void aNonNumericIdIsA400() throws Exception {
    mvc.perform(delete("/api/habits/abc"))
        .andExpect(status().isBadRequest())
        .andExpect(content().contentTypeCompatibleWith(PROBLEM));
  }

  @Test
  void unknownPathsAre404ProblemDetailsNotTheWhitelabelPage() throws Exception {
    mvc.perform(get("/api/nope"))
        .andExpect(status().isNotFound())
        .andExpect(content().contentTypeCompatibleWith(PROBLEM))
        .andExpect(jsonPath("$.instance", endsWith("/api/nope")));
  }

  // ---- helpers ----

  private ResultActions create(String name) throws Exception {
    return postJson("/api/habits", "{\"name\":\"" + name + "\"}");
  }

  private ResultActions list() throws Exception {
    return mvc.perform(get("/api/habits").param("today", TODAY));
  }

  private ResultActions postJson(String path, String body) throws Exception {
    return mvc.perform(post(path).contentType(MediaType.APPLICATION_JSON).content(body));
  }

  private ResultActions patchJson(String path, String body) throws Exception {
    return mvc.perform(patch(path).contentType(MediaType.APPLICATION_JSON).content(body));
  }

  private static long idOf(ResultActions created) throws Exception {
    String body =
        created.andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
    return ((Number) JsonPath.read(body, "$.id")).longValue();
  }

  private void assertNoHabitsStored() {
    assertThat(jdbc.queryForObject("select count(*) from habits", Integer.class)).isZero();
  }
}
