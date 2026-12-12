package dev.streakly.checkin;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import dev.streakly.TestAccounts;
import dev.streakly.TestcontainersConfiguration;
import dev.streakly.account.AccountService;
import jakarta.persistence.EntityManagerFactory;
import java.time.LocalDate;
import java.time.ZoneOffset;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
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

/** Check-in endpoints and the streaks they produce, against a real Postgres. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class CheckInApiIT {

  /** A client-local "today" for the list; well in the past, so it is never "in the future". */
  private static final LocalDate TODAY = LocalDate.of(2026, 12, 10);

  private static final MediaType PROBLEM = MediaType.APPLICATION_PROBLEM_JSON;

  @Autowired WebApplicationContext context;
  @Autowired AccountService accounts;
  MockMvc mvc;
  @Autowired JdbcTemplate jdbc;
  @Autowired EntityManagerFactory entityManagerFactory;

  @BeforeEach
  void logInAsANewAccount() {
    mvc = TestAccounts.mvcAs(context, TestAccounts.create(accounts, "owner@example.test"));
  }

  @AfterEach
  void cleanUp() {
    jdbc.update("delete from accounts"); // habits and check-ins go with them
  }

  // ---- PUT ----

  @Test
  void puttingTheSameDayTwiceReturns204BothTimesAndStoresOneRow() throws Exception {
    long habit = createHabit("Read");

    tick(habit, TODAY).andExpect(status().isNoContent());
    tick(habit, TODAY).andExpect(status().isNoContent());

    assertThat(rows(habit, TODAY)).isEqualTo(1);
  }

  @Test
  void putOnAnUnknownHabitReturns404() throws Exception {
    tick(999_999, TODAY)
        .andExpect(status().isNotFound())
        .andExpect(content().contentTypeCompatibleWith(PROBLEM))
        .andExpect(jsonPath("$.title").value("Habit not found"));
  }

  @Test
  void aDayAfterUtcTodayPlusOneIsRejected() throws Exception {
    long habit = createHabit("Read");
    LocalDate utcToday = LocalDate.now(ZoneOffset.UTC);

    tick(habit, utcToday.plusDays(2))
        .andExpect(status().isBadRequest())
        .andExpect(content().contentTypeCompatibleWith(PROBLEM))
        .andExpect(jsonPath("$.title").value("Day is in the future"));
    assertThat(rows(habit, utcToday.plusDays(2))).isZero();
  }

  @Test
  void utcTodayPlusOneIsAllowedForClientsAheadOfUtc() throws Exception {
    long habit = createHabit("Read");
    LocalDate utcTomorrow = LocalDate.now(ZoneOffset.UTC).plusDays(1);

    tick(habit, utcTomorrow).andExpect(status().isNoContent());
    assertThat(rows(habit, utcTomorrow)).isEqualTo(1);
  }

  @ParameterizedTest
  @ValueSource(strings = {"2026-13-01", "today", "10-12-2026"})
  void aMalformedDayIs400(String day) throws Exception {
    long habit = createHabit("Read");
    mvc.perform(put("/api/habits/{id}/check-ins/{day}", habit, day))
        .andExpect(status().isBadRequest())
        .andExpect(content().contentTypeCompatibleWith(PROBLEM));
  }

  // ---- DELETE ----

  @Test
  void deleteRemovesTheCheckIn() throws Exception {
    long habit = createHabit("Read");
    tick(habit, TODAY);

    untick(habit, TODAY).andExpect(status().isNoContent());

    assertThat(rows(habit, TODAY)).isZero();
  }

  @Test
  void deletingAnUncheckedDayReturns204() throws Exception {
    long habit = createHabit("Read");

    untick(habit, TODAY).andExpect(status().isNoContent());
    untick(habit, TODAY).andExpect(status().isNoContent());
  }

  @Test
  void deleteOnAnUnknownHabitReturns404() throws Exception {
    untick(999_999, TODAY)
        .andExpect(status().isNotFound())
        .andExpect(content().contentTypeCompatibleWith(PROBLEM));
  }

  @Test
  void deleteOnlyAffectsThatHabitAndDay() throws Exception {
    long read = createHabit("Read");
    long run = createHabit("Run");
    tick(read, TODAY);
    tick(read, TODAY.minusDays(1));
    tick(run, TODAY);

    untick(read, TODAY);

    assertThat(rows(read, TODAY.minusDays(1))).isEqualTo(1);
    assertThat(rows(run, TODAY)).isEqualTo(1);
  }

  // ---- streaks in GET /api/habits ----

  @Test
  void theListShowsStreaksAndTheLastSevenDays() throws Exception {
    long habit = createHabit("Read");
    tick(habit, TODAY.minusDays(1));
    tick(habit, TODAY.minusDays(2));
    tick(habit, TODAY.minusDays(4));

    list()
        .andExpect(jsonPath("$[0].currentStreak").value(2)) // today not ticked yet: from yesterday
        .andExpect(jsonPath("$[0].longestStreak").value(2))
        .andExpect(jsonPath("$[0].last7Days.length()").value(7))
        .andExpect(jsonPath("$[0].last7Days[0].day").value("2026-12-04"))
        .andExpect(jsonPath("$[0].last7Days[2].done").value(true)) // Dec 6
        .andExpect(jsonPath("$[0].last7Days[3].done").value(false)) // Dec 7
        .andExpect(jsonPath("$[0].last7Days[4].done").value(true)) // Dec 8
        .andExpect(jsonPath("$[0].last7Days[5].done").value(true)) // Dec 9
        .andExpect(jsonPath("$[0].last7Days[6].day").value("2026-12-10"))
        .andExpect(jsonPath("$[0].last7Days[6].done").value(false));

    tick(habit, TODAY);

    list()
        .andExpect(jsonPath("$[0].currentStreak").value(3))
        .andExpect(jsonPath("$[0].longestStreak").value(3))
        .andExpect(jsonPath("$[0].last7Days[6].done").value(true));
  }

  @Test
  void eachHabitGetsItsOwnStreaks() throws Exception {
    long read = createHabit("Read");
    long run = createHabit("Run");
    tick(read, TODAY);
    tick(run, TODAY.minusDays(10));
    tick(run, TODAY.minusDays(11));

    list()
        .andExpect(jsonPath("$[0].id").value(read))
        .andExpect(jsonPath("$[0].currentStreak").value(1))
        .andExpect(jsonPath("$[0].longestStreak").value(1))
        .andExpect(jsonPath("$[1].id").value(run))
        .andExpect(jsonPath("$[1].currentStreak").value(0))
        .andExpect(jsonPath("$[1].longestStreak").value(2));
  }

  @Test
  void theListUsesTheSameNumberOfQueriesWhateverTheNumberOfHabits() throws Exception {
    createHabitWithCheckIns("Only");
    long withOneHabit = statementsForOneListCall();

    for (int i = 0; i < 5; i++) {
      createHabitWithCheckIns("Habit " + i);
    }
    long withSixHabits = statementsForOneListCall();

    assertThat(withOneHabit).isEqualTo(2); // the account's habits, then their check-ins
    assertThat(withSixHabits).isEqualTo(withOneHabit);
  }

  // ---- helpers ----

  private long statementsForOneListCall() throws Exception {
    Statistics stats = entityManagerFactory.unwrap(SessionFactory.class).getStatistics();
    stats.setStatisticsEnabled(true);
    stats.clear();
    list().andExpect(status().isOk()).andExpect(jsonPath("$[0].currentStreak").value(3));
    long count = stats.getPrepareStatementCount();
    stats.setStatisticsEnabled(false);
    return count;
  }

  private void createHabitWithCheckIns(String name) throws Exception {
    long habit = createHabit(name);
    for (int i = 0; i < 3; i++) {
      tick(habit, TODAY.minusDays(i)).andExpect(status().isNoContent());
    }
  }

  private long createHabit(String name) throws Exception {
    String body =
        mvc.perform(
                post("/api/habits")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"name\":\"" + name + "\"}"))
            .andExpect(status().isCreated())
            .andReturn()
            .getResponse()
            .getContentAsString();
    return ((Number) JsonPath.read(body, "$.id")).longValue();
  }

  private ResultActions tick(long habit, LocalDate day) throws Exception {
    return mvc.perform(put("/api/habits/{id}/check-ins/{day}", habit, day));
  }

  private ResultActions untick(long habit, LocalDate day) throws Exception {
    return mvc.perform(delete("/api/habits/{id}/check-ins/{day}", habit, day));
  }

  private ResultActions list() throws Exception {
    return mvc.perform(get("/api/habits").param("today", TODAY.toString()));
  }

  private int rows(long habit, LocalDate day) {
    return jdbc.queryForObject(
        "select count(*) from check_ins where habit_id = ? and day = ?", Integer.class, habit, day);
  }
}
