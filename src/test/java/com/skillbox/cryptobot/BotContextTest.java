package com.skillbox.cryptobot;

import static org.assertj.core.api.Assertions.assertThat;

import com.skillbox.cryptobot.client.BinanceClient;
import com.skillbox.cryptobot.service.Subscriptions;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.scheduling.config.FixedDelayTask;
import org.springframework.scheduling.config.ScheduledTask;
import org.springframework.scheduling.config.ScheduledTaskHolder;
import org.telegram.telegrambots.extensions.bots.commandbot.commands.IBotCommand;
import org.telegram.telegrambots.meta.TelegramBotsApi;

@SpringBootTest(
    properties = {
      "telegram.bot.username=test_bot",
      "telegram.bot.token=test",
      "spring.datasource.url=${BOT_TEST_DB_URL}",
      "spring.datasource.username=${BOT_TEST_DB_USER}",
      "spring.datasource.password=${BOT_TEST_DB_PASSWORD}",
      "spring.datasource.hikari.maximum-pool-size=1",
      "spring.datasource.hikari.connection-init-sql=CREATE TEMP TABLE session_marker(id int); SET"
          + " search_path TO pg_temp"
    })
@EnabledIfEnvironmentVariable(named = "BOT_TEST_DB_URL", matches = ".+")
class BotContextTest {
  @MockBean private TelegramBotsApi telegramApi;
  @MockBean private BinanceClient binance;
  @Autowired private Subscriptions subscriptions;
  @Autowired private ScheduledTaskHolder scheduler;
  @Autowired private List<IBotCommand> commands;

  @Test
  void wiresCommandsDatabaseAndTwoMinutePolling() {
    assertThat(commands)
        .extracting(IBotCommand::getCommandIdentifier)
        .containsExactlyInAnyOrder(
            "start", "get_price", "subscribe", "get_subscription", "unsubscribe");
    subscriptions.subscribe(178, BigDecimal.TEN);
    assertThat(subscriptions.target(178)).contains(BigDecimal.TEN);
    assertThat(scheduler.getScheduledTasks())
        .extracting(ScheduledTask::getTask)
        .singleElement()
        .isInstanceOfSatisfying(
            FixedDelayTask.class, task -> assertThat(task.getInterval()).isEqualTo(120000L));
  }
}
