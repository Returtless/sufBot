package com.otr.suf.bot.ollama;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.BodyInserters;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.util.Map;

/**
 * Простейший клиент для локального Ollama.
 * На старте используем нестриминговый режим: получаем полный ответ целиком.
 */
@Component
public class OllamaClient {

    private final WebClient webClient;

    public OllamaClient(
            @Value("${ollama.base-url:http://localhost:11434}") String baseUrl
    ) {
        this.webClient = WebClient.builder()
                .baseUrl(baseUrl)
                .build();
    }

    /**
     * Вызов модели без стриминга. Ожидаем, что Ollama вернёт финальный текст в поле "response".
     *
     * Это заглушка: при интеграции мы уточним точный JSON-формат ответа для gemma3-12b.
     */
    public String generateSimpleAnswer(String prompt) {
        // Пример минимального тела запроса для Ollama /api/generate
        Map<String, Object> requestBody = Map.of(
                "model", "gemma3:12b",
                "prompt", prompt,
                "stream", false
        );

        // Здесь не обрабатываем ошибки детально, это будет развернуто позже.
        @SuppressWarnings("unchecked")
        Map<String, Object> response = webClient.post()
                .uri("/api/generate")
                .contentType(MediaType.APPLICATION_JSON)
                .body(BodyInserters.fromValue(requestBody))
                .retrieve()
                .bodyToMono(Map.class)
                .onErrorResume(ex -> Mono.just(Map.of("response", "Ошибка при запросе к локальной модели: " + ex.getMessage())))
                .block();

        Object text = response != null ? response.get("response") : null;
        return text != null ? text.toString() : "";
    }
}


