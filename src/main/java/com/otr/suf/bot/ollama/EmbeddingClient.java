package com.otr.suf.bot.ollama;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.BodyInserters;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * Клиент для получения эмбеддингов из Ollama.
 * Требуется установленная модель эмбеддингов, например "nomic-embed-text".
 */
@Component
public class EmbeddingClient {

    private final WebClient webClient;
    private final String embeddingModel;

    public EmbeddingClient(
            @Value("${ollama.base-url:http://localhost:11434}") String baseUrl,
            @Value("${ollama.embedding-model:nomic-embed-text}") String embeddingModel
    ) {
        this.webClient = WebClient.builder()
                .baseUrl(baseUrl)
                .build();
        this.embeddingModel = embeddingModel;
    }

    /**
     * Получить эмбеддинг одного текста.
     */
    public List<Double> embedText(String text) {
        if (text == null || text.isBlank()) {
            return Collections.emptyList();
        }

        Map<String, Object> body = Map.of(
                "model", embeddingModel,
                "input", text
        );

        EmbeddingResponse response = webClient.post()
                .uri("/api/embeddings")
                .contentType(MediaType.APPLICATION_JSON)
                .body(BodyInserters.fromValue(body))
                .retrieve()
                .bodyToMono(EmbeddingResponse.class)
                .onErrorResume(ex -> Mono.empty())
                .block();

        if (response == null || response.embeddings == null || response.embeddings.isEmpty()) {
            return Collections.emptyList();
        }

        // Ожидаем один эмбеддинг на один входной текст.
        return response.embeddings.get(0);
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private static class EmbeddingResponse {
        @JsonProperty("embeddings")
        List<List<Double>> embeddings;
    }
}


