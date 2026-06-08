ALTER TABLE search_subscriptions
    ADD COLUMN property_type VARCHAR(16) NULL,
    ADD COLUMN bina_category_id INT NULL,
    ADD COLUMN city_id INT NULL,
    ADD COLUMN city_name VARCHAR(120) NULL,
    ADD COLUMN area_sqm INT NULL,
    ADD COLUMN land_sot INT NULL,
    ADD COLUMN room_count INT NULL,
    MODIFY COLUMN keywords VARCHAR(500) NULL,
    MODIFY COLUMN sources VARCHAR(255) NOT NULL DEFAULT 'bina';

CREATE TABLE user_conversation_sessions (
    chat_id BIGINT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    state VARCHAR(64) NOT NULL,
    draft_json TEXT NOT NULL,
    updated_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    CONSTRAINT fk_conversation_user FOREIGN KEY (user_id) REFERENCES telegram_users (id) ON DELETE CASCADE
);
