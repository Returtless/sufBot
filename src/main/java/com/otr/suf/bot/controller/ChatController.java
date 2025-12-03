package com.otr.suf.bot.controller;

import com.otr.suf.bot.model.ChatRequest;
import com.otr.suf.bot.model.ChatResponse;
import com.otr.suf.bot.service.ChatService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST-контроллер универсального чат-API.
 * Позже к этим endpoint-ам можно будет подключить Telegram-бота или другие клиенты.
 */
@RestController
@RequestMapping("/api/chat")
@Tag(name = "Chat API", description = "API для общения с чат-ботом")
@SecurityRequirement(name = "basicAuth")
public class ChatController {

    private final ChatService chatService;

    public ChatController(ChatService chatService) {
        this.chatService = chatService;
    }

    /**
     * Простой endpoint для запроса ответа от чат-бота.
     * На первом этапе: без стриминга, один ответ целиком.
     */
    @Operation(
            summary = "Отправить сообщение чат-боту",
            description = "Отправляет сообщение пользователя чат-боту и получает ответ. " +
                    "Чат-бот использует базу знаний для поиска релевантной информации и генерирует ответ через LLM (Gemma3-12B)."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Успешный ответ от чат-бота",
                    content = @Content(schema = @Schema(implementation = ChatResponse.class))),
            @ApiResponse(responseCode = "401", description = "Не авторизован"),
            @ApiResponse(responseCode = "400", description = "Неверный формат запроса")
    })
    @PostMapping
    public ResponseEntity<ChatResponse> chat(@RequestBody ChatRequest request) {
        ChatResponse response = chatService.processUserMessage(request);
        return ResponseEntity.ok(response);
    }
}


