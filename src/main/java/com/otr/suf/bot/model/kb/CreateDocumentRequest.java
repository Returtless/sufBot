package com.otr.suf.bot.model.kb;

/**
 * Запрос на создание документа базы знаний.
 * На первом этапе принимаем просто сырой текст.
 */
public class CreateDocumentRequest {

    /**
     * Название документа (удобочитаемое).
     */
    private String title;

    /**
     * Полный текст документа, который нужно разбить на чанки.
     */
    private String content;

    /**
     * Язык документа (ru, en и т.д.). По умолчанию "ru".
     */
    private String language = "ru";

    /**
     * Версия документа (например, "1.0", "2.3").
     */
    private String version;

    /**
     * Тип документа: MANUAL (руководство), REGULATION (регламент), FAQ (часто задаваемые вопросы), OTHER.
     */
    private String documentType = "OTHER";

    /**
     * Строковый делитель чанков. Если указан, текст сначала делится по этому разделителю,
     * затем при необходимости длинные секции дополнительно режутся по длине.
     */
    private String chunkSeparator;

    /**
     * Максимальный размер чанка (в символах). Если не задан, используется значение по умолчанию (1000).
     */
    private Integer maxChunkSize;

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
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

    public String getDocumentType() {
        return documentType;
    }

    public void setDocumentType(String documentType) {
        this.documentType = documentType;
    }

    public String getChunkSeparator() {
        return chunkSeparator;
    }

    public void setChunkSeparator(String chunkSeparator) {
        this.chunkSeparator = chunkSeparator;
    }

    public Integer getMaxChunkSize() {
        return maxChunkSize;
    }

    public void setMaxChunkSize(Integer maxChunkSize) {
        this.maxChunkSize = maxChunkSize;
    }
}


