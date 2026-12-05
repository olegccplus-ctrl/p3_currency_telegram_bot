CREATE TABLE IF NOT EXISTS subscribers (
    id UUID PRIMARY KEY,
    telegram_user_id BIGINT NOT NULL UNIQUE,
    target_price NUMERIC CHECK (target_price > 0),
    last_notified_at TIMESTAMPTZ
);
