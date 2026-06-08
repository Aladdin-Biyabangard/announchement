CREATE TABLE telegram_users (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    chat_id BIGINT NOT NULL UNIQUE,
    username VARCHAR(255),
    first_name VARCHAR(255),
    language_code VARCHAR(16),
    created_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3)
);

CREATE TABLE search_subscriptions (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    name VARCHAR(120) NOT NULL,
    sources VARCHAR(255) NOT NULL,
    keywords VARCHAR(500) NOT NULL,
    min_price BIGINT,
    max_price BIGINT,
    city VARCHAR(120),
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    CONSTRAINT fk_subscription_user FOREIGN KEY (user_id) REFERENCES telegram_users (id) ON DELETE CASCADE
);

CREATE INDEX idx_subscriptions_active ON search_subscriptions (active);

CREATE TABLE seen_listings (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    subscription_id BIGINT NOT NULL,
    source VARCHAR(32) NOT NULL,
    external_id VARCHAR(64) NOT NULL,
    notified_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    CONSTRAINT fk_seen_subscription FOREIGN KEY (subscription_id) REFERENCES search_subscriptions (id) ON DELETE CASCADE,
    CONSTRAINT uq_seen_listing UNIQUE (subscription_id, source, external_id)
);

CREATE TABLE app_state (
    state_key VARCHAR(64) PRIMARY KEY,
    state_value VARCHAR(512) NOT NULL,
    updated_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3)
);
