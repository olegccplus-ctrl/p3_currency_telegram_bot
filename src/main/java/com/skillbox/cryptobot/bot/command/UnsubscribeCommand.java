package com.skillbox.cryptobot.bot.command;

import com.skillbox.cryptobot.service.Subscriptions;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.telegram.telegrambots.meta.bots.AbsSender;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;

@Service
@RequiredArgsConstructor
public class UnsubscribeCommand extends ChatCommand {
  private final Subscriptions subscriptions;

  @Override
  public String getCommandIdentifier() {
    return "unsubscribe";
  }

  @Override
  public String getDescription() {
    return "Отменяет подписку";
  }

  @Override
  protected void handle(AbsSender sender, long chatId, long userId, String[] arguments)
      throws TelegramApiException {
    subscriptions.cancel(userId);
    reply(sender, chatId, "Подписка отменена");
  }
}
