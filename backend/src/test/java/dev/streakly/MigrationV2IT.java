package dev.streakly;

import static org.assertj.core.api.Assertions.assertThat;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

/**
 * V2 runs against a database that already has pre-accounts data, as production did: habits with no
 * owner are removed, with their check-ins. Plain Flyway and JDBC, no Spring.
 */
@Testcontainers
class MigrationV2IT {

  @Container
  static final PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:16-alpine");

  @Test
  void v2RemovesOwnerlessHabitsAndTheirCheckIns() throws Exception {
    flyway("1").migrate();
    try (Connection db = connect();
        Statement sql = db.createStatement()) {
      sql.execute("insert into habits (id, name) values (1, 'Read'), (2, 'Run')");
      sql.execute(
          "insert into check_ins (habit_id, day) values (1, '2026-12-01'), (2, '2026-12-02')");
    }

    flyway(null).migrate();

    try (Connection db = connect();
        Statement sql = db.createStatement()) {
      assertThat(count(sql, "habits")).isZero();
      assertThat(count(sql, "check_ins")).isZero();
      assertThat(count(sql, "accounts")).isZero();
    }
  }

  private static Flyway flyway(String target) {
    var config =
        Flyway.configure()
            .dataSource(postgres.getJdbcUrl(), postgres.getUsername(), postgres.getPassword());
    if (target != null) {
      config.target(target);
    }
    return config.load();
  }

  private static Connection connect() throws Exception {
    return DriverManager.getConnection(
        postgres.getJdbcUrl(), postgres.getUsername(), postgres.getPassword());
  }

  private static int count(Statement sql, String table) throws Exception {
    try (ResultSet rows = sql.executeQuery("select count(*) from " + table)) {
      rows.next();
      return rows.getInt(1);
    }
  }
}
