package com.otr.suf.bot.model;

/**
 * Ответ чат-бота для клиента.
 */
public class ChatResponse {

    /**
     * Ответ модели (финальный текст для пользователя).
     */
    private String answer;

    public ChatResponse() {
    }

    public ChatResponse(String answer) {
        this.answer = answer;
    }

    public String getAnswer() {
        return answer;
    }

    public void setAnswer(String answer) {
        this.answer = answer;
    }
}


