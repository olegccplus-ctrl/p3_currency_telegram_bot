package com.skillbox.cryptobot.bot.command;

import com.skillbox.cryptobot.service.Subscriptions;
import com.skillbox.cryptobot.utils.TextUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.telegram.telegrambots.meta.bots.AbsSender;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;

@Service
@RequiredArgsConstructor
public class GetSubscriptionCommand extends ChatCommand {
  private final Subscriptions subscriptions;

  @Override
  public String getCommandIdentifier() {
    return "get_subscription";
  }

  @Override
  public String getDescription() {
    return "Возвращает текущую подписку";
  }

  @Override
  protected void handle(AbsSender sender, long chatId, long userId, String[] arguments)
      throws TelegramApiException {
    var text =
        subscriptions
            .target(userId)
            .map(price -> "Вы подписаны на стоимость биткоина " + TextUtil.toString(price) + " USD")
            .orElse("Активные подписки отсутствуют");
    reply(sender, chatId, text);
  }
}
