package com.skillbox.cryptobot.configuration;

import com.skillbox.cryptobot.bot.CryptoBot;
import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.telegram.telegrambots.meta.TelegramBotsApi;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;
import org.telegram.telegrambots.updatesreceivers.DefaultBotSession;

@Configuration
public class TelegramBotConfiguration {
  @Bean
  Clock clock() {
    return Clock.systemUTC();
  }

  @Bean
  TelegramBotsApi telegramBotsApi(CryptoBot bot) throws TelegramApiException {
    var api = new TelegramBotsApi(DefaultBotSession.class);
    api.registerBot(bot);
    return api;
  }
}
