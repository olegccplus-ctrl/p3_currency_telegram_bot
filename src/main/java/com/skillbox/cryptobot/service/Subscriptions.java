package com.skillbox.cryptobot.service;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class Subscriptions {
  private final JdbcTemplate jdbc;

  public void register(long userId) {
    jdbc.update(
        """
        INSERT INTO subscribers (id, telegram_user_id) VALUES (?, ?)
        ON CONFLICT (telegram_user_id) DO NOTHING
        """,
        UUID.randomUUID(),
        userId);
  }

  public void subscribe(long userId, BigDecimal target) {
    jdbc.update(
        """
        INSERT INTO subscribers (id, telegram_user_id, target_price) VALUES (?, ?, ?)
        ON CONFLICT (telegram_user_id) DO UPDATE SET target_price = EXCLUDED.target_price
        """,
        UUID.randomUUID(),
        userId,
        target);
  }

  public Optional<BigDecimal> target(long userId) {
    return jdbc.query(
        "SELECT target_price FROM subscribers WHERE telegram_user_id = ?",
        rs -> rs.next() ? Optional.ofNullable(rs.getBigDecimal(1)) : Optional.empty(),
        userId);
  }

  public void cancel(long userId) {
    jdbc.update("UPDATE subscribers SET target_price = NULL WHERE telegram_user_id = ?", userId);
  }

  public List<Long> eligible(BigDecimal price, Instant cutoff) {
    return jdbc.queryForList(
        """
        SELECT telegram_user_id FROM subscribers WHERE target_price > ?
          AND (last_notified_at IS NULL OR last_notified_at <= ?)
        ORDER BY telegram_user_id
        """,
        Long.class,
        price,
        Timestamp.from(cutoff));
  }

  public boolean lockEligible(long userId, BigDecimal price, Instant cutoff) {
    return jdbc.query(
        """
        SELECT id FROM subscribers WHERE telegram_user_id = ? AND target_price > ?
          AND (last_notified_at IS NULL OR last_notified_at <= ?) FOR UPDATE
        """,
        rs -> {
          return rs.next();
        },
        userId,
        price,
        Timestamp.from(cutoff));
  }

  public void notified(long userId, Instant sentAt) {
    jdbc.update(
        "UPDATE subscribers SET last_notified_at = ? WHERE telegram_user_id = ?",
        Timestamp.from(sentAt),
        userId);
  }
}
