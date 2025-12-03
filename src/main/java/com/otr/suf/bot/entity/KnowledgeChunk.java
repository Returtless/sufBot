package com.otr.suf.bot.entity;

import jakarta.persistence.*;

/**
 * Текстовый чанк документа базы знаний.
 * Эмбеддинги и доп. метаданные добавим позже (через pgvector или внешнее хранилище).
 */
@Entity
@Table(name = "knowledge_chunk")
public class KnowledgeChunk {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "document_id", nullable = false)
    private KnowledgeDocument document;

    /**
     * Порядковый номер чанка в документе.
     */
    @Column(name = "chunk_index")
    private Integer chunkIndex;

    /**
     * Сам текст чанка (после разбиения документа).
     */
    @Column(name = "content", length = 8000)
    private String content;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public KnowledgeDocument getDocument() {
        return document;
    }

    public void setDocument(KnowledgeDocument document) {
        this.document = document;
    }

    public Integer getChunkIndex() {
        return chunkIndex;
    }

    public void setChunkIndex(Integer chunkIndex) {
        this.chunkIndex = chunkIndex;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }
}


