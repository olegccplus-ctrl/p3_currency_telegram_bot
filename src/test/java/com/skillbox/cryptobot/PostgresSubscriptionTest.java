package com.skillbox.cryptobot;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.skillbox.cryptobot.bot.CryptoBot;
import com.skillbox.cryptobot.client.BinanceClient;
import com.skillbox.cryptobot.service.PriceAlerts;
import com.skillbox.cryptobot.service.PriceMonitor;
import com.skillbox.cryptobot.service.Subscriptions;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.SingleConnectionDataSource;
import org.springframework.jdbc.datasource.init.ScriptUtils;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;

@EnabledIfEnvironmentVariable(named = "BOT_TEST_DB_URL", matches = ".+")
class PostgresSubscriptionTest {
  @Test
  void verifiesSubscriptionsAndNotificationBoundaries() throws Exception {
    var db =
        new SingleConnectionDataSource(
            System.getenv("BOT_TEST_DB_URL"),
            System.getenv("BOT_TEST_DB_USER"),
            System.getenv("BOT_TEST_DB_PASSWORD"),
            true);
    try {
      // pg_temp isolates the schema and disappears when this connection closes.
      var jdbc = new JdbcTemplate(db);
      jdbc.execute("CREATE TEMP TABLE session_marker (id integer)");
      jdbc.execute("SET search_path TO pg_temp");
      ScriptUtils.executeSqlScript(db.getConnection(), new ClassPathResource("schema.sql"));
      var subscriptions = new Subscriptions(jdbc);
      subscriptions.register(1);
      UUID id = jdbc.queryForObject("select id from subscribers", UUID.class);
      assertThat(subscriptions.target(1)).isEmpty();
      subscriptions.subscribe(1, new BigDecimal("30"));
      subscriptions.register(1);
      assertThat(subscriptions.target(1)).contains(new BigDecimal("30"));
      subscriptions.subscribe(1, new BigDecimal("20"));
      assertThat(jdbc.queryForObject("select id from subscribers", UUID.class)).isEqualTo(id);
      verifyAlerts(subscriptions);
      subscriptions.cancel(1);
      subscriptions.cancel(1);
      assertThat(subscriptions.target(1)).isEmpty();
    } finally {
      db.destroy();
    }
  }

  private void verifyAlerts(Subscriptions subscriptions) throws Exception {
    var client = mock(BinanceClient.class);
    when(client.getBitcoinPrice())
        .thenReturn(
            new BigDecimal("20"), BigDecimal.TEN, BigDecimal.TEN, BigDecimal.TEN, BigDecimal.TEN);
    var bot = mock(CryptoBot.class);
    var clock = mock(Clock.class);
    var start = Instant.parse("2026-01-01T00:00:00Z");
    when(clock.instant()).thenReturn(start);
    var alerts = new PriceAlerts(subscriptions, bot, clock, Duration.ofMinutes(10));
    var job = new PriceMonitor(client, subscriptions, alerts);
    job.checkPrice();
    verifyNoInteractions(bot);
    when(bot.execute(any(SendMessage.class)))
        .thenThrow(new TelegramApiException("unavailable"))
        .thenReturn(null);
    job.checkPrice();
    job.checkPrice();
    when(clock.instant()).thenReturn(start.plusSeconds(599));
    job.checkPrice();
    verify(bot, times(2)).execute(any(SendMessage.class));
    when(clock.instant()).thenReturn(start.plusSeconds(600));
    job.checkPrice();
    verify(bot, times(3)).execute(any(SendMessage.class));
    verify(client, times(5)).getBitcoinPrice();
  }
}
