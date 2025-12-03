package com.otr.suf.bot.model.kb;

/**
 * DTO для отображения чанка документа.
 */
public class KnowledgeChunkDto {

    private Long id;
    private Integer chunkIndex;
    private String content;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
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


