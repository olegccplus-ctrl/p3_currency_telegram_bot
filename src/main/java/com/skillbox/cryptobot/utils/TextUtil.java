package com.skillbox.cryptobot.utils;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.util.Locale;

public final class TextUtil {
  private TextUtil() {}

  public static String toString(BigDecimal price) {
    var format = NumberFormat.getNumberInstance(Locale.forLanguageTag("ru-RU"));
    format.setMaximumFractionDigits(Math.max(0, price.scale()));
    return format.format(price);
  }
}
