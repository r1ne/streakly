package dev.streakly;

import java.time.Clock;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
public class StreaklyApiApplication {

  public static void main(String[] args) {
    SpringApplication.run(StreaklyApiApplication.class, args);
  }

  /** The server's clock, injected so date rules can be tested with a fixed one. */
  @Bean
  Clock clock() {
    return Clock.systemUTC();
  }
}
