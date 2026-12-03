package com.skillbox.cryptobot.bot.command;

import com.skillbox.cryptobot.service.Subscriptions;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.telegram.telegrambots.meta.bots.AbsSender;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;

@Service
@RequiredArgsConstructor
public class StartCommand extends ChatCommand {
  private final Subscriptions subscriptions;

  @Override
  public String getCommandIdentifier() {
    return "start";
  }

  @Override
  public String getDescription() {
    return "Запускает бота";
  }

  @Override
  protected void handle(AbsSender sender, long chatId, long userId, String[] arguments)
      throws TelegramApiException {
    subscriptions.register(userId);
    reply(
        sender,
        chatId,
        """
        Привет! Данный бот помогает отслеживать стоимость биткоина.
        Поддерживаемые команды:
        /subscribe [число] — подписаться на стоимость биткоина в USD
        /get_price — получить стоимость биткоина
        /get_subscription — получить текущую подписку
        /unsubscribe — отменить подписку
        """
            .stripTrailing());
  }
}
