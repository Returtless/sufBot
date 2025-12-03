package com.otr.suf.bot.model;

/**
 * Запрос от клиента (Telegram-бот, веб и т.д.) к чат-боту.
 */
public class ChatRequest {

    /**
     * Идентификатор пользователя (например, telegram user id).
     */
    private String userId;

    /**
     * Текст сообщения пользователя.
     */
    private String message;

    public String getUserId() {
        return userId;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }
}


