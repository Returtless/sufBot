package com.otr.suf.bot.repository;

import com.otr.suf.bot.entity.KnowledgeChunk;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface KnowledgeChunkRepository extends JpaRepository<KnowledgeChunk, Long> {

    /**
     * Простой поиск по вхождению подстроки (для H2 и fallback-режима).
     */
    List<KnowledgeChunk> findByContentContainingIgnoreCase(String text, Pageable pageable);

    /**
     * Получить чанки документа с пагинацией.
     */
    Page<KnowledgeChunk> findByDocumentIdOrderByChunkIndexAsc(Long documentId, Pageable pageable);

    /**
     * Полнотекстовый поиск PostgreSQL.
     * Работает только в профиле postgres.
     *
     * В БД рекомендуется создать индекс:
     *   CREATE INDEX IF NOT EXISTS idx_knowledge_chunk_content_ft
     *     ON knowledge_chunk USING GIN (to_tsvector('russian', content));
     */
    @Query(
            value = """
                    SELECT *
                    FROM knowledge_chunk
                    WHERE to_tsvector('russian', content) @@ plainto_tsquery('russian', :query)
                    ORDER BY ts_rank(to_tsvector('russian', content), plainto_tsquery('russian', :query)) DESC
                    LIMIT :limit
                    """,
            nativeQuery = true
    )
    List<KnowledgeChunk> searchFullTextPostgres(@Param("query") String query, @Param("limit") int limit);
}


