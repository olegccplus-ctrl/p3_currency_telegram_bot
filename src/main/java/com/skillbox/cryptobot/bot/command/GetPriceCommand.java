package com.skillbox.cryptobot.bot.command;

import com.skillbox.cryptobot.client.BinanceClient;
import com.skillbox.cryptobot.utils.TextUtil;
import java.io.IOException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.telegram.telegrambots.meta.bots.AbsSender;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;

@Service
@RequiredArgsConstructor
public class GetPriceCommand extends ChatCommand {
  private final BinanceClient client;

  @Override
  public String getCommandIdentifier() {
    return "get_price";
  }

  @Override
  public String getDescription() {
    return "Возвращает цену биткоина в USD";
  }

  @Override
  protected void handle(AbsSender sender, long chatId, long userId, String[] arguments)
      throws TelegramApiException, IOException {
    reply(
        sender,
        chatId,
        "Текущая цена биткоина " + TextUtil.toString(client.getBitcoinPrice()) + " USD");
  }
}
