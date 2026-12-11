package dev.streakly;

import static org.assertj.core.api.Assertions.assertThat;

import javax.net.SocketFactory;
import org.junit.jupiter.api.Test;

/**
 * Production's JDBC URL names {@code com.google.cloud.sql.postgres.SocketFactory}. If the connector
 * were missing from the runtime classpath, the API would fail at start-up in Cloud Run only, so
 * check it here.
 */
class CloudSqlConnectorTest {

  @Test
  void cloudSqlSocketFactoryIsOnTheRuntimeClasspath() throws Exception {
    Class<?> factory = Class.forName("com.google.cloud.sql.postgres.SocketFactory");
    assertThat(SocketFactory.class).isAssignableFrom(factory);
  }
}
