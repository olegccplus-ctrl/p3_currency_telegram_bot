package com.skillbox.cryptobot;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.skillbox.cryptobot.client.BinanceClient;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class BinanceClientTest {
  private final AtomicReference<String> body = new AtomicReference<>();
  private HttpServer server;
  private BinanceClient client;

  @BeforeEach
  void start() throws IOException {
    server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
    server.createContext(
        "/price",
        exchange -> {
          byte[] bytes = body.get().getBytes(StandardCharsets.UTF_8);
          exchange.sendResponseHeaders(200, bytes.length);
          try (var output = exchange.getResponseBody()) {
            output.write(bytes);
          }
        });
    server.start();
    client =
        new BinanceClient(
            URI.create("http://127.0.0.1:" + server.getAddress().getPort() + "/price"));
  }

  @AfterEach
  void stop() {
    server.stop(0);
  }

  @Test
  void readsFreshQuotesAndRejectsMissingPrices() throws Exception {
    body.set("{\"price\":\"34680.589\"}");
    assertThat(client.getBitcoinPrice()).isEqualByComparingTo("34680.589");
    body.set("{\"price\":\"31506.598\"}");
    assertThat(client.getBitcoinPrice()).isEqualByComparingTo("31506.598");
    body.set("{\"msg\":\"unavailable\"}");
    assertThatThrownBy(client::getBitcoinPrice).isInstanceOf(IOException.class);
  }
}
