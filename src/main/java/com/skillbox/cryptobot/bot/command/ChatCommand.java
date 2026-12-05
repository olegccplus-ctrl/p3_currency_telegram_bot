package com.skillbox.cryptobot.bot.command;

import java.io.IOException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataAccessException;
import org.telegram.telegrambots.extensions.bots.commandbot.commands.IBotCommand;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.objects.Message;
import org.telegram.telegrambots.meta.bots.AbsSender;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;

@Slf4j
abstract class ChatCommand implements IBotCommand {
  @Override
  public final void processMessage(AbsSender sender, Message message, String[] arguments) {
    var chatId = message.getChatId();
    try {
      try {
        handle(sender, chatId, message.getFrom().getId(), arguments);
      } catch (IOException e) {
        log.warn("Не удалось получить курс для /{}", getCommandIdentifier(), e);
        reply(sender, chatId, "Не удалось получить текущую цену биткоина. Попробуйте позже.");
      } catch (DataAccessException e) {
        log.error("Ошибка базы данных при выполнении /{}", getCommandIdentifier(), e);
        reply(sender, chatId, "Не удалось обработать подписку. Попробуйте позже.");
      }
    } catch (TelegramApiException e) {
      log.warn(
          "Telegram не подтвердил ответ на /{} ({})",
          getCommandIdentifier(),
          e.getClass().getSimpleName());
    }
  }

  protected abstract void handle(AbsSender sender, long chatId, long userId, String[] arguments)
      throws TelegramApiException, IOException;

  protected void reply(AbsSender sender, long chatId, String text) throws TelegramApiException {
    sender.execute(new SendMessage(Long.toString(chatId), text));
  }
}
