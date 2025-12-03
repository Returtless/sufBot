package com.otr.suf.bot.repository;

import com.otr.suf.bot.entity.KnowledgeDocument;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface KnowledgeDocumentRepository extends JpaRepository<KnowledgeDocument, Long> {

    /**
     * Поиск документов с фильтрами по языку, типу и версии.
     * Все фильтры опциональны: если параметр null, он игнорируется.
     */
    @Query(
            value = """
                    SELECT *
                    FROM knowledge_document
                    WHERE (:language IS NULL OR language = :language)
                      AND (:docType IS NULL OR document_type = :docType)
                      AND (:version IS NULL OR version = :version)
                    ORDER BY created_at DESC
                    """,
            countQuery = """
                    SELECT count(*)
                    FROM knowledge_document
                    WHERE (:language IS NULL OR language = :language)
                      AND (:docType IS NULL OR document_type = :docType)
                      AND (:version IS NULL OR version = :version)
                    """,
            nativeQuery = true
    )
    Page<KnowledgeDocument> searchDocuments(
            @Param("language") String language,
            @Param("docType") String documentType,
            @Param("version") String version,
            Pageable pageable
    );
}

