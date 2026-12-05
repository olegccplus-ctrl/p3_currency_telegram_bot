package com.skillbox.cryptobot.service;

import com.skillbox.cryptobot.bot.CryptoBot;
import com.skillbox.cryptobot.utils.TextUtil;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;

@Service
public class PriceAlerts {
  private final Subscriptions subscriptions;
  private final CryptoBot bot;
  private final Clock clock;
  private final Duration cooldown;

  public PriceAlerts(
      Subscriptions subscriptions,
      CryptoBot bot,
      Clock clock,
      @Value("${telegram.bot.notify.cooldown}") Duration cooldown) {
    if (cooldown.isZero() || cooldown.isNegative()) {
      throw new IllegalArgumentException("Notification cooldown must be positive");
    }
    this.subscriptions = subscriptions;
    this.bot = bot;
    this.clock = clock;
    this.cooldown = cooldown;
  }

  public Instant cutoff() {
    return clock.instant().minus(cooldown);
  }

  @Transactional
  public void notifyIfEligible(long userId, BigDecimal price) throws TelegramApiException {
    if (subscriptions.lockEligible(userId, price, cutoff())) {
      bot.execute(
          new SendMessage(
              Long.toString(userId),
              "Пора покупать, стоимость биткоина " + TextUtil.toString(price) + " USD"));
      subscriptions.notified(userId, clock.instant());
    }
  }
}
