CREATE TABLE IF NOT EXISTS knowledge_chunk_embedding (
    chunk_id       BIGINT PRIMARY KEY REFERENCES knowledge_chunk (id) ON DELETE CASCADE,
    embedding_json TEXT NOT NULL
);


