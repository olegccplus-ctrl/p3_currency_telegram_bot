package com.skillbox.cryptobot;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.skillbox.cryptobot.bot.command.GetPriceCommand;
import com.skillbox.cryptobot.bot.command.GetSubscriptionCommand;
import com.skillbox.cryptobot.bot.command.StartCommand;
import com.skillbox.cryptobot.bot.command.SubscribeCommand;
import com.skillbox.cryptobot.bot.command.UnsubscribeCommand;
import com.skillbox.cryptobot.client.BinanceClient;
import com.skillbox.cryptobot.service.Subscriptions;
import java.math.BigDecimal;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.objects.Message;
import org.telegram.telegrambots.meta.api.objects.User;
import org.telegram.telegrambots.meta.bots.AbsSender;

class BotCommandTest {
  private final Subscriptions subscriptions = mock(Subscriptions.class);
  private final BinanceClient client = mock(BinanceClient.class);
  private final AbsSender sender = mock(AbsSender.class);
  private final Message message = mock(Message.class);
  private static final String[] NONE = {};
  private static final long USER_ID = 123L;

  @BeforeEach
  void setup() {
    var user = mock(User.class);
    when(user.getId()).thenReturn(USER_ID);
    when(message.getFrom()).thenReturn(user);
    when(message.getChatId()).thenReturn(456L);
  }

  @Test
  void registersAndListsCommands() throws Exception {
    new StartCommand(subscriptions).processMessage(sender, message, NONE);
    verify(subscriptions).register(USER_ID);
    assertThat(answer()).contains("/subscribe", "/get_subscription", "/unsubscribe", "/get_price");
  }

  @Test
  void storesExactPriceAndShowsCurrentQuote() throws Exception {
    when(client.getBitcoinPrice()).thenReturn(new BigDecimal("10.001"));
    new SubscribeCommand(subscriptions, client)
        .processMessage(sender, message, new String[] {"20,15"});
    verify(subscriptions).subscribe(USER_ID, new BigDecimal("20.15"));
    var replies = ArgumentCaptor.forClass(SendMessage.class);
    verify(sender, times(2)).execute(replies.capture());
    assertThat(replies.getAllValues())
        .extracting(SendMessage::getText)
        .containsExactly(
            "Новая подписка создана на стоимость 20,15 USD", "Текущая цена биткоина 10,001 USD");
  }

  @ParameterizedTest
  @ValueSource(strings = {"-1", "0", "NaN", "1e5", "2.3.4", "", "12 USD"})
  void rejectsInvalidTargets(String value) throws Exception {
    new SubscribeCommand(subscriptions, client)
        .processMessage(sender, message, value.isEmpty() ? NONE : value.split(" "));
    verifyNoInteractions(subscriptions, client);
    verify(sender).execute(any(SendMessage.class));
  }

  @Test
  void reportsAndCancelsSubscription() throws Exception {
    when(subscriptions.target(USER_ID))
        .thenReturn(Optional.of(BigDecimal.TEN))
        .thenReturn(Optional.empty());
    var command = new GetSubscriptionCommand(subscriptions);
    command.processMessage(sender, message, NONE);
    new UnsubscribeCommand(subscriptions).processMessage(sender, message, NONE);
    command.processMessage(sender, message, NONE);
    verify(subscriptions).cancel(USER_ID);
    var replies = ArgumentCaptor.forClass(SendMessage.class);
    verify(sender, times(3)).execute(replies.capture());
    assertThat(replies.getAllValues())
        .extracting(SendMessage::getText)
        .containsExactly(
            "Вы подписаны на стоимость биткоина 10 USD",
            "Подписка отменена",
            "Активные подписки отсутствуют");
  }

  @Test
  void showsPriceFailureToUser() throws Exception {
    when(client.getBitcoinPrice()).thenThrow(new java.io.IOException("unavailable"));
    new GetPriceCommand(client).processMessage(sender, message, NONE);
    assertThat(answer()).contains("Не удалось получить текущую цену");
  }

  private String answer() throws Exception {
    var reply = ArgumentCaptor.forClass(SendMessage.class);
    verify(sender).execute(reply.capture());
    assertThat(reply.getValue().getChatId()).isEqualTo("456");
    return reply.getValue().getText();
  }
}
