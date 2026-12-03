package com.skillbox.cryptobot.client;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.math.BigDecimal;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class BinanceClient {
  private final HttpClient http =
      HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
  private final ObjectMapper mapper = new ObjectMapper();
  private final HttpRequest request;

  public BinanceClient(@Value("${binance.api.getPrice}") URI uri) {
    request = HttpRequest.newBuilder(uri).timeout(Duration.ofSeconds(10)).GET().build();
  }

  public BigDecimal getBitcoinPrice() throws IOException {
    try {
      var response = http.send(request, HttpResponse.BodyHandlers.ofByteArray());
      if (response.statusCode() != 200) {
        throw new IOException("Binance returned HTTP " + response.statusCode());
      }
      var root = mapper.readTree(response.body());
      var raw = root == null ? "" : root.path("price").asText();
      if (!raw.matches("[0-9]{1,20}(\\.[0-9]{1,16})?")) {
        throw new IOException("Missing or invalid Binance price");
      }
      var price = new BigDecimal(raw);
      if (price.signum() <= 0) {
        throw new IOException("Non-positive Binance price");
      }
      return price;
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      throw new IOException("Interrupted while requesting Binance price", e);
    }
  }
}
