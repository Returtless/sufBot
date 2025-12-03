-- Устанавливаем расширение pgvector (если его нет)
CREATE EXTENSION IF NOT EXISTS vector;

-- Удаляем старую таблицу с JSON эмбеддингами (данные будут потеряны, но это нормально для миграции)
DROP TABLE IF EXISTS knowledge_chunk_embedding;

-- Создаём новую таблицу с типом vector
CREATE TABLE knowledge_chunk_embedding (
    chunk_id BIGINT PRIMARY KEY REFERENCES knowledge_chunk (id) ON DELETE CASCADE,
    embedding vector(768) NOT NULL  -- 768 размерность для nomic-embed-text, можно изменить при необходимости
);

-- Создаём индекс для быстрого векторного поиска (используем HNSW для производительности)
CREATE INDEX IF NOT EXISTS idx_knowledge_chunk_embedding_vector 
    ON knowledge_chunk_embedding 
    USING hnsw (embedding vector_cosine_ops);

