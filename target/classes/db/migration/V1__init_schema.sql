CREATE TABLE IF NOT EXISTS users (
    id              BIGSERIAL PRIMARY KEY,
    username        VARCHAR(255) NOT NULL UNIQUE,
    password_hash   VARCHAR(255) NOT NULL,
    roles           VARCHAR(512),
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE IF NOT EXISTS chat_message_log (
    id               BIGSERIAL PRIMARY KEY,
    external_user_id VARCHAR(255),
    user_message     TEXT,
    bot_answer       TEXT,
    created_at       TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE IF NOT EXISTS knowledge_document (
    id          BIGSERIAL PRIMARY KEY,
    title       VARCHAR(1024) NOT NULL,
    source_path VARCHAR(2048),
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE IF NOT EXISTS knowledge_chunk (
    id           BIGSERIAL PRIMARY KEY,
    document_id  BIGINT NOT NULL REFERENCES knowledge_document (id) ON DELETE CASCADE,
    chunk_index  INTEGER,
    content      TEXT
);

-- Полнотекстовый индекс по содержимому чанков
CREATE INDEX IF NOT EXISTS idx_knowledge_chunk_content_ft
    ON knowledge_chunk
    USING GIN (to_tsvector('russian', content));


