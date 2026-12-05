package com.skillbox.cryptobot.service;

import com.skillbox.cryptobot.client.BinanceClient;
import java.io.IOException;
import java.math.BigDecimal;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataAccessException;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;

@Service
@RequiredArgsConstructor
@Slf4j
public class PriceMonitor {
  private final BinanceClient client;
  private final Subscriptions subscriptions;
  private final PriceAlerts alerts;

  @Scheduled(fixedDelayString = "${binance.api.poll-interval}")
  public void checkPrice() {
    try {
      var price = client.getBitcoinPrice();
      subscriptions.eligible(price, alerts.cutoff()).forEach(id -> notify(id, price));
    } catch (IOException | DataAccessException e) {
      log.warn("Не удалось проверить курс и подписки", e);
    }
  }

  private void notify(long userId, BigDecimal price) {
    try {
      alerts.notifyIfEligible(userId, price);
    } catch (TelegramApiException e) {
      log.warn(
          "Telegram не подтвердил уведомление для {} ({})", userId, e.getClass().getSimpleName());
    } catch (DataAccessException e) {
      log.error("Ошибка базы данных при обработке уведомления для {}", userId, e);
    }
  }
}
