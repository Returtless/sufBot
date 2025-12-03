package com.otr.suf.bot.service;

import com.otr.suf.bot.entity.KnowledgeChunk;
import com.otr.suf.bot.model.ChatRequest;
import com.otr.suf.bot.model.ChatResponse;
import com.otr.suf.bot.ollama.OllamaClient;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Сервис высокого уровня для обработки сообщений пользователей.
 * Здесь происходит обращение к базе знаний и вызовы локальной LLM через Ollama.
 */
@Service
public class ChatService {

    private final OllamaClient ollamaClient;
    private final ChatLogService chatLogService;
    private final KnowledgeService knowledgeService;

    public ChatService(OllamaClient ollamaClient,
                       ChatLogService chatLogService,
                       KnowledgeService knowledgeService) {
        this.ollamaClient = ollamaClient;
        this.chatLogService = chatLogService;
        this.knowledgeService = knowledgeService;
    }

    public ChatResponse processUserMessage(ChatRequest request) {
        String userMessage = request.getMessage();

        // 1. Ищем релевантные чанки в базе знаний (пока метод-заглушка, но интерфейс уже есть).
        List<KnowledgeChunk> chunks = knowledgeService.searchRelevantChunks(userMessage, 5);

        StringBuilder contextBuilder = new StringBuilder();
        for (KnowledgeChunk chunk : chunks) {
            contextBuilder
                    .append("- ")
                    .append(chunk.getContent())
                    .append("\n\n");
        }

        String contextText = contextBuilder.toString();

        // 2. Формируем промпт для модели с учётом контекста.
        String prompt = """
                Ты — интеллектуальный помощник по продукту "Система управления финансами" (СУФ).
                Твоя задача — давать максимально точные, понятные и безопасные ответы.
                
                Ниже приведён контекст из базы знаний (документы и инструкции по СУФ).
                Опирайся на него в первую очередь. Если информации недостаточно или её нет,
                честно сообщи об этом и постарайся дать общий безопасный совет без выдумывания деталей.
                
                Контекст из базы знаний:
                %s
                
                Вопрос пользователя:
                %s
                """.formatted(contextText, userMessage);

        String modelAnswer = ollamaClient.generateSimpleAnswer(prompt);
        ChatResponse response = new ChatResponse(modelAnswer);

        // 3. Логируем диалог для последующего анализа качества ответов.
        chatLogService.logMessage(request.getUserId(), userMessage, modelAnswer);

        return response;
    }
}
