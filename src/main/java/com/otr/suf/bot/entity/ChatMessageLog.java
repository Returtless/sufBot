package com.otr.suf.bot.entity;

import jakarta.persistence.*;

import java.time.OffsetDateTime;

/**
 * Лог диалога: вопрос пользователя и ответ бота.
 */
@Entity
@Table(name = "chat_message_log")
public class ChatMessageLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * Идентификатор пользователя со стороны клиента (например, telegram user id).
     * Позже можно заменить на внешний ключ на UserAccount.
     */
    @Column(name = "external_user_id")
    private String externalUserId;

    @Column(name = "user_message", length = 4000)
    private String userMessage;

    @Column(name = "bot_answer", length = 8000)
    private String botAnswer;

    @Column(name = "created_at", nullable = false)
    private OffsetDateTime createdAt = OffsetDateTime.now();

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getExternalUserId() {
        return externalUserId;
    }

    public void setExternalUserId(String externalUserId) {
        this.externalUserId = externalUserId;
    }

    public String getUserMessage() {
        return userMessage;
    }

    public void setUserMessage(String userMessage) {
        this.userMessage = userMessage;
    }

    public String getBotAnswer() {
        return botAnswer;
    }

    public void setBotAnswer(String botAnswer) {
        this.botAnswer = botAnswer;
    }

    public OffsetDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(OffsetDateTime createdAt) {
        this.createdAt = createdAt;
    }
}


