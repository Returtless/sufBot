package com.otr.suf.bot.service;

import com.otr.suf.bot.entity.ChatMessageLog;
import com.otr.suf.bot.repository.ChatMessageLogRepository;
import org.springframework.stereotype.Service;

/**
 * Сервис для сохранения истории диалогов.
 */
@Service
public class ChatLogService {

    private final ChatMessageLogRepository chatMessageLogRepository;

    public ChatLogService(ChatMessageLogRepository chatMessageLogRepository) {
        this.chatMessageLogRepository = chatMessageLogRepository;
    }

    public void logMessage(String externalUserId, String userMessage, String botAnswer) {
        ChatMessageLog log = new ChatMessageLog();
        log.setExternalUserId(externalUserId);
        log.setUserMessage(userMessage);
        log.setBotAnswer(botAnswer);
        chatMessageLogRepository.save(log);
    }
}


