package com.otr.suf.bot.entity;

import jakarta.persistence.*;

import java.time.OffsetDateTime;

/**
 * Документ базы знаний (набор инструкций, регламент, описание модуля и т.д.).
 */
@Entity
@Table(name = "knowledge_document")
public class KnowledgeDocument {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * Удобочитаемое имя документа (например, "Руководство пользователя СУФ, v1.2").
     */
    @Column(nullable = false)
    private String title;

    /**
     * Опциональный путь к исходному файлу (PDF/DOCX и т.п.) или внешний идентификатор.
     */
    @Column(name = "source_path")
    private String sourcePath;

    /**
     * Язык документа (ru, en и т.д.). По умолчанию "ru".
     */
    @Column(name = "language", nullable = false)
    private String language = "ru";

    /**
     * Версия документа (например, "1.0", "2.3").
     */
    @Column(name = "version")
    private String version;

    /**
     * Тип документа: MANUAL (руководство), REGULATION (регламент), FAQ (часто задаваемые вопросы), OTHER.
     */
    @Enumerated(EnumType.STRING)
    @Column(name = "document_type")
    private DocumentType documentType = DocumentType.OTHER;

    @Column(name = "created_at", nullable = false)
    private OffsetDateTime createdAt = OffsetDateTime.now();

    public enum DocumentType {
        MANUAL,      // Руководство
        REGULATION,  // Регламент
        FAQ,         // Часто задаваемые вопросы
        OTHER        // Прочее
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getSourcePath() {
        return sourcePath;
    }

    public void setSourcePath(String sourcePath) {
        this.sourcePath = sourcePath;
    }

    public OffsetDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(OffsetDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public String getLanguage() {
        return language;
    }

    public void setLanguage(String language) {
        this.language = language;
    }

    public String getVersion() {
        return version;
    }

    public void setVersion(String version) {
        this.version = version;
    }

    public DocumentType getDocumentType() {
        return documentType;
    }

    public void setDocumentType(DocumentType documentType) {
        this.documentType = documentType;
    }
}


