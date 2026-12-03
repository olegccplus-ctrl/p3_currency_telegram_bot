package com.skillbox.cryptobot.bot.command;

import com.skillbox.cryptobot.client.BinanceClient;
import com.skillbox.cryptobot.service.Subscriptions;
import com.skillbox.cryptobot.utils.TextUtil;
import java.io.IOException;
import java.math.BigDecimal;
import java.util.regex.Pattern;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.telegram.telegrambots.meta.bots.AbsSender;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;

@Service
@RequiredArgsConstructor
public class SubscribeCommand extends ChatCommand {
  private static final Pattern PRICE = Pattern.compile("[0-9]{1,20}(?:[.,][0-9]{1,16})?");
  private final Subscriptions subscriptions;
  private final BinanceClient client;

  @Override
  public String getCommandIdentifier() {
    return "subscribe";
  }

  @Override
  public String getDescription() {
    return "Создаёт или изменяет подписку";
  }

  @Override
  protected void handle(AbsSender sender, long chatId, long userId, String[] arguments)
      throws TelegramApiException, IOException {
    if (arguments.length != 1 || !PRICE.matcher(arguments[0]).matches()) {
      reply(sender, chatId, "Введите положительную цену, например /subscribe 34600");
      return;
    }
    var target = new BigDecimal(arguments[0].replace(',', '.'));
    if (target.signum() == 0) {
      reply(sender, chatId, "Цена должна быть больше нуля.");
      return;
    }
    subscriptions.subscribe(userId, target);
    reply(
        sender,
        chatId,
        "Новая подписка создана на стоимость " + TextUtil.toString(target) + " USD");
    reply(
        sender,
        chatId,
        "Текущая цена биткоина " + TextUtil.toString(client.getBitcoinPrice()) + " USD");
  }
}
