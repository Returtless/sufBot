package com.otr.suf.bot.service;

import com.otr.suf.bot.entity.KnowledgeChunk;
import com.otr.suf.bot.entity.KnowledgeDocument;
import com.otr.suf.bot.model.kb.CreateDocumentRequest;
import com.otr.suf.bot.model.kb.KnowledgeChunkDto;
import com.otr.suf.bot.model.kb.KnowledgeDocumentDto;
import com.otr.suf.bot.ollama.EmbeddingClient;
import com.otr.suf.bot.ollama.OllamaClient;
import com.otr.suf.bot.repository.KnowledgeChunkRepository;
import com.otr.suf.bot.repository.KnowledgeDocumentRepository;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Service;
import jakarta.persistence.EntityManager;
import jakarta.persistence.Query;

import java.util.*;
import java.util.stream.Collectors;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

/**
 * Сервис работы с базой знаний.
 * Пока заглушка: возвращает пустой список чанков.
 * Позже здесь появятся:
 *  - разбиение документов на чанки,
 *  - генерация эмбеддингов,
 *  - гибридный поиск (BM25 + вектора),
 *  - повторное ранжирование через LLM.
 */
@Service
public class KnowledgeService {

    private final KnowledgeChunkRepository knowledgeChunkRepository;
    private final KnowledgeDocumentRepository knowledgeDocumentRepository;
    private final Environment environment;
    private final EmbeddingClient embeddingClient;
    private final OllamaClient ollamaClient;
    private final EntityManager entityManager;

    public KnowledgeService(KnowledgeChunkRepository knowledgeChunkRepository,
                            KnowledgeDocumentRepository knowledgeDocumentRepository,
                            Environment environment,
                            EmbeddingClient embeddingClient,
                            OllamaClient ollamaClient,
                            EntityManager entityManager) {
        this.knowledgeChunkRepository = knowledgeChunkRepository;
        this.knowledgeDocumentRepository = knowledgeDocumentRepository;
        this.environment = environment;
        this.embeddingClient = embeddingClient;
        this.ollamaClient = ollamaClient;
        this.entityManager = entityManager;
    }

    /**
     * Удобный метод для создания документа из сырых текста и заголовка.
     */
    public KnowledgeDocumentDto createDocumentWithChunks(String title, String content) {
        CreateDocumentRequest req = new CreateDocumentRequest();
        req.setTitle(title);
        req.setContent(content);
        return createDocumentWithChunks(req);
    }

    /**
     * Создание документа и разбиение текста на чанки фиксированного размера.
     */
    public KnowledgeDocumentDto createDocumentWithChunks(CreateDocumentRequest request) {
        KnowledgeDocument doc = new KnowledgeDocument();
        doc.setTitle(request.getTitle());
        doc.setLanguage(request.getLanguage() != null ? request.getLanguage() : "ru");
        doc.setVersion(request.getVersion());
        if (request.getDocumentType() != null) {
            try {
                doc.setDocumentType(KnowledgeDocument.DocumentType.valueOf(request.getDocumentType().toUpperCase()));
            } catch (IllegalArgumentException e) {
                doc.setDocumentType(KnowledgeDocument.DocumentType.OTHER);
            }
        }
        KnowledgeDocument savedDoc = knowledgeDocumentRepository.save(doc);

        int maxLen = request.getMaxChunkSize() != null && request.getMaxChunkSize() > 0
                ? request.getMaxChunkSize()
                : 1000;

        List<ChunkPart> parts;
        if (request.getChunkSeparator() != null && !request.getChunkSeparator().isBlank()) {
            parts = splitBySeparator(request.getContent(), request.getChunkSeparator(), maxLen);
        } else {
            parts = splitToChunks(request.getContent(), maxLen);
        }

        List<KnowledgeChunk> chunks = parts.stream()
                .map(pair -> {
                    KnowledgeChunk chunk = new KnowledgeChunk();
                    chunk.setDocument(savedDoc);
                    chunk.setChunkIndex(pair.index());
                    chunk.setContent(pair.content());
                    return chunk;
                })
                .collect(Collectors.toList());

        if (!chunks.isEmpty()) {
            knowledgeChunkRepository.saveAll(chunks);
            // Генерация и сохранение эмбеддингов для сохранённых чанков.
            generateAndSaveEmbeddings(chunks);
        }

        return toDto(savedDoc);
    }

    /**
     * Получить список документов с пагинацией и фильтрами.
     */
    public Page<KnowledgeDocumentDto> listDocuments(
            String language,
            String documentType,
            String version,
            int page,
            int size
    ) {
        Pageable pageable = PageRequest.of(page, size);
        Page<KnowledgeDocument> docsPage = knowledgeDocumentRepository.searchDocuments(
                normalizeFilter(language),
                normalizeFilter(documentType),
                normalizeFilter(version),
                pageable
        );
        return docsPage.map(this::toDto);
    }

    /**
     * Получить один документ по id.
     */
    public KnowledgeDocumentDto getDocument(Long id) {
        KnowledgeDocument doc = knowledgeDocumentRepository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Документ не найден: id=" + id));
        return toDto(doc);
    }

    /**
     * Удалить документ и все его чанки.
     * Чанки удаляются каскадно на уровне БД (ON DELETE CASCADE).
     */
    public void deleteDocument(Long id) {
        if (!knowledgeDocumentRepository.existsById(id)) {
            throw new NoSuchElementException("Документ не найден: id=" + id);
        }
        knowledgeDocumentRepository.deleteById(id);
    }

    /**
     * Получить чанки документа с пагинацией.
     */
    public Page<KnowledgeChunkDto> getDocumentChunks(Long documentId, int page, int size) {
        Pageable pageable = PageRequest.of(page, size);
        Page<KnowledgeChunk> chunksPage = knowledgeChunkRepository
                .findByDocumentIdOrderByChunkIndexAsc(documentId, pageable);

        return chunksPage.map(this::toChunkDto);
    }

    /**
     * Обновить содержимое чанка.
     * При изменении текста чанка эмбеддинг пересчитывается и сохраняется в pgvector.
     */
    public KnowledgeChunkDto updateChunkContent(Long chunkId, String newContent) {
        KnowledgeChunk chunk = knowledgeChunkRepository.findById(chunkId)
                .orElseThrow(() -> new NoSuchElementException("Чанк не найден: id=" + chunkId));
        chunk.setContent(newContent);
        KnowledgeChunk saved = knowledgeChunkRepository.save(chunk);

        // Пересчитываем эмбеддинг для обновлённого чанка.
        generateAndSaveEmbeddings(Collections.singletonList(saved));

        return toChunkDto(saved);
    }

    /**
     * Удалить чанк. Эмбеддинг удалится каскадно (foreign key ON DELETE CASCADE).
     */
    public void deleteChunk(Long chunkId) {
        if (!knowledgeChunkRepository.existsById(chunkId)) {
            throw new NoSuchElementException("Чанк не найден: id=" + chunkId);
        }
        knowledgeChunkRepository.deleteById(chunkId);
    }

    private KnowledgeDocumentDto toDto(KnowledgeDocument doc) {
        KnowledgeDocumentDto dto = new KnowledgeDocumentDto();
        dto.setId(doc.getId());
        dto.setTitle(doc.getTitle());
        dto.setSourcePath(doc.getSourcePath());
        dto.setLanguage(doc.getLanguage());
        dto.setVersion(doc.getVersion());
        dto.setDocumentType(doc.getDocumentType() != null ? doc.getDocumentType().name() : null);
        dto.setCreatedAt(doc.getCreatedAt());
        return dto;
    }

    private KnowledgeChunkDto toChunkDto(KnowledgeChunk chunk) {
        KnowledgeChunkDto dto = new KnowledgeChunkDto();
        dto.setId(chunk.getId());
        dto.setChunkIndex(chunk.getChunkIndex());
        dto.setContent(chunk.getContent());
        return dto;
    }

    private List<ChunkPart> splitToChunks(String text, int maxLen) {
        if (text == null || text.isEmpty()) {
            return Collections.emptyList();
        }
        List<ChunkPart> result = new ArrayList<>();
        int index = 0;
        int pos = 0;
        while (pos < text.length()) {
            int end = Math.min(pos + maxLen, text.length());
            String part = text.substring(pos, end);
            result.add(new ChunkPart(index++, part));
            pos = end;
        }
        return result;
    }

    /**
     * Делит текст на секции по строковому разделителю, затем каждая секция при необходимости
     * дополнительно режется по длине maxLen.
     */
    private List<ChunkPart> splitBySeparator(String text, String separator, int maxLen) {
        if (text == null || text.isBlank()) {
            return Collections.emptyList();
        }
        List<ChunkPart> result = new ArrayList<>();
        int index = 0;

        String[] sections = text.split(java.util.regex.Pattern.quote(separator));
        for (String section : sections) {
            String s = section.strip();
            if (s.isEmpty()) {
                continue;
            }
            // Восстанавливаем разделитель в начале секции, чтобы он оставался в тексте чанка.
            String withSeparator = separator + s;

            int pos = 0;
            while (pos < withSeparator.length()) {
                int end = Math.min(pos + maxLen, withSeparator.length());
                String part = withSeparator.substring(pos, end);
                result.add(new ChunkPart(index++, part));
                pos = end;
            }
        }
        return result;
    }

    private record ChunkPart(int index, String content) {
    }

    /**
     * Поиск релевантных чанков по текстовому запросу с использованием гибридного поиска
     * (векторный + полнотекстовый) и переранжировки через LLM.
     */
    public List<KnowledgeChunk> searchRelevantChunks(String query, int limit) {
        if (query == null || query.isBlank()) {
            return Collections.emptyList();
        }

        boolean postgresProfileActive = Arrays.stream(environment.getActiveProfiles())
                .anyMatch(p -> p.equalsIgnoreCase("postgres"));

        if (postgresProfileActive) {
            try {
                // Гибридный поиск: получаем кандидатов из векторного и полнотекстового поиска
                List<ScoredChunk> hybridResults = hybridSearch(query, limit * 2); // Берём в 2 раза больше для переранжировки
                
                if (!hybridResults.isEmpty()) {
                    // Переранжировка через LLM: выбираем самые релевантные чанки
                    return rerankChunks(query, hybridResults, limit);
                }
            } catch (Exception ex) {
                // Fallback на простой поиск при ошибках
            }
        }

        // Fallback: простой поиск по подстроке
        return knowledgeChunkRepository.findByContentContainingIgnoreCase(
                query,
                org.springframework.data.domain.PageRequest.of(0, limit)
        );
    }

    /**
     * Гибридный поиск: комбинирует векторный и полнотекстовый поиск.
     * Возвращает чанки с нормализованными скорами (0-1).
     */
    private List<ScoredChunk> hybridSearch(String query, int candidateLimit) {
        List<ScoredChunk> vectorResults = searchByVectorPgVector(query, candidateLimit);
        List<ScoredChunk> fullTextResults = searchByFullText(query, candidateLimit);

        // Объединяем результаты и нормализуем скоринг
        Map<Long, ScoredChunk> combined = new HashMap<>();

        // Нормализуем векторные скоры (максимальный скор = 1.0)
        double maxVectorScore = vectorResults.stream()
                .mapToDouble(ScoredChunk::score)
                .max()
                .orElse(1.0);
        if (maxVectorScore > 0) {
            for (ScoredChunk sc : vectorResults) {
                double normalizedScore = sc.score() / maxVectorScore;
                combined.put(sc.chunk().getId(), new ScoredChunk(sc.chunk(), normalizedScore * 0.6)); // 60% веса для векторов
            }
        }

        // Нормализуем полнотекстовые скоры
        double maxFullTextScore = fullTextResults.stream()
                .mapToDouble(ScoredChunk::score)
                .max()
                .orElse(1.0);
        if (maxFullTextScore > 0) {
            for (ScoredChunk sc : fullTextResults) {
                double normalizedScore = sc.score() / maxFullTextScore;
                ScoredChunk existing = combined.get(sc.chunk().getId());
                if (existing != null) {
                    // Комбинируем скоры: векторный (60%) + полнотекстовый (40%)
                    double combinedScore = existing.score() + normalizedScore * 0.4;
                    combined.put(sc.chunk().getId(), new ScoredChunk(sc.chunk(), combinedScore));
                } else {
                    combined.put(sc.chunk().getId(), new ScoredChunk(sc.chunk(), normalizedScore * 0.4));
                }
            }
        }

        return combined.values().stream()
                .sorted(Comparator.comparingDouble(ScoredChunk::score).reversed())
                .limit(candidateLimit)
                .collect(Collectors.toList());
    }

    /**
     * Векторный поиск через pgvector.
     */
    private List<ScoredChunk> searchByVectorPgVector(String query, int limit) {
        List<Double> queryVector = embeddingClient.embedText(query);
        if (queryVector.isEmpty()) {
            return Collections.emptyList();
        }

        try {
            // Преобразуем вектор в строку для PostgreSQL
            String vectorString = "[" + queryVector.stream()
                    .map(d -> String.format("%.6f", d))
                    .collect(Collectors.joining(",")) + "]";

            // Выполняем SQL запрос через EntityManager для гибкости
            Query nativeQuery = entityManager.createNativeQuery(
                    """
                    SELECT kc.id, kc.chunk_index, kc.content, kc.document_id,
                           1 - (ke.embedding <=> CAST(:embeddingVector AS vector)) AS similarity
                    FROM knowledge_chunk kc
                    JOIN knowledge_chunk_embedding ke ON kc.id = ke.chunk_id
                    ORDER BY ke.embedding <=> CAST(:embeddingVector AS vector)
                    LIMIT :limit
                    """
            );
            nativeQuery.setParameter("embeddingVector", vectorString);
            nativeQuery.setParameter("limit", limit);

            @SuppressWarnings("unchecked")
            List<Object[]> results = nativeQuery.getResultList();

            List<ScoredChunk> scored = new ArrayList<>();
            for (Object[] row : results) {
                KnowledgeChunk chunk = new KnowledgeChunk();
                chunk.setId(((Number) row[0]).longValue());
                chunk.setChunkIndex(((Number) row[1]).intValue());
                chunk.setContent((String) row[2]);
                // Загружаем документ для связи
                KnowledgeDocument doc = knowledgeDocumentRepository.findById(((Number) row[3]).longValue()).orElse(null);
                chunk.setDocument(doc);

                double similarity = ((Number) row[4]).doubleValue();
                scored.add(new ScoredChunk(chunk, similarity));
            }
            return scored;
        } catch (Exception e) {
            return Collections.emptyList();
        }
    }

    /**
     * Полнотекстовый поиск через PostgreSQL tsvector.
     */
    private List<ScoredChunk> searchByFullText(String query, int limit) {
        try {
            List<KnowledgeChunk> chunks = knowledgeChunkRepository.searchFullTextPostgres(query, limit);
            // Для полнотекстового поиска используем фиксированный скор (можно улучшить через ts_rank)
            return chunks.stream()
                    .map(chunk -> new ScoredChunk(chunk, 1.0))
                    .collect(Collectors.toList());
        } catch (Exception e) {
            return Collections.emptyList();
        }
    }

    /**
     * Переранжировка чанков через LLM: просим модель выбрать самые релевантные.
     */
    private List<KnowledgeChunk> rerankChunks(String query, List<ScoredChunk> candidates, int finalLimit) {
        if (candidates.isEmpty() || candidates.size() <= finalLimit) {
            return candidates.stream().map(ScoredChunk::chunk).collect(Collectors.toList());
        }

        try {
            // Формируем промпт для переранжировки
            StringBuilder promptBuilder = new StringBuilder();
            promptBuilder.append("Ты помощник для выбора наиболее релевантных фрагментов текста.\n");
            promptBuilder.append("Пользователь задал вопрос: ").append(query).append("\n\n");
            promptBuilder.append("Ниже представлены ").append(candidates.size()).append(" фрагментов текста из базы знаний.\n");
            promptBuilder.append("Выбери ТОЛЬКО самые релевантные фрагменты для ответа на вопрос пользователя.\n");
            promptBuilder.append("Верни номера выбранных фрагментов через запятую (например: 1,3,5).\n\n");

            for (int i = 0; i < candidates.size(); i++) {
                promptBuilder.append("Фрагмент ").append(i + 1).append(":\n");
                promptBuilder.append(candidates.get(i).chunk().getContent()).append("\n\n");
            }

            String llmResponse = ollamaClient.generateSimpleAnswer(promptBuilder.toString());
            
            // Парсим ответ LLM: извлекаем номера выбранных фрагментов
            List<Integer> selectedIndices = parseSelectedIndices(llmResponse, candidates.size());
            
            if (selectedIndices.isEmpty()) {
                // Если парсинг не удался, возвращаем топ по скору
                return candidates.stream()
                        .limit(finalLimit)
                        .map(ScoredChunk::chunk)
                        .collect(Collectors.toList());
            }

            // Возвращаем выбранные чанки в порядке их релевантности
            return selectedIndices.stream()
                    .filter(idx -> idx >= 0 && idx < candidates.size())
                    .limit(finalLimit)
                    .map(idx -> candidates.get(idx).chunk())
                    .collect(Collectors.toList());
        } catch (Exception e) {
            // При ошибке возвращаем топ по скору
            return candidates.stream()
                    .limit(finalLimit)
                    .map(ScoredChunk::chunk)
                    .collect(Collectors.toList());
        }
    }

    /**
     * Парсит ответ LLM и извлекает номера выбранных фрагментов.
     */
    private List<Integer> parseSelectedIndices(String llmResponse, int maxIndex) {
        List<Integer> indices = new ArrayList<>();
        // Ищем числа в ответе
        String[] parts = llmResponse.split("[,\\s]+");
        for (String part : parts) {
            try {
                int idx = Integer.parseInt(part.trim()) - 1; // Конвертируем в 0-based индекс
                if (idx >= 0 && idx < maxIndex) {
                    indices.add(idx);
                }
            } catch (NumberFormatException ignored) {
                // Пропускаем нечисловые части
            }
        }
        return indices;
    }

    /**
     * Генерация и сохранение эмбеддингов для чанков через pgvector.
     */
    private void generateAndSaveEmbeddings(List<KnowledgeChunk> chunks) {
        for (KnowledgeChunk chunk : chunks) {
            List<Double> vector = embeddingClient.embedText(chunk.getContent());
            if (vector.isEmpty()) {
                continue;
            }
            try {
                // Преобразуем вектор в строку для PostgreSQL pgvector
                String vectorString = "[" + vector.stream()
                        .map(d -> String.format("%.6f", d))
                        .collect(Collectors.joining(",")) + "]";

                // Сохраняем через native SQL запрос для работы с типом vector
                Query insertQuery = entityManager.createNativeQuery(
                        """
                        INSERT INTO knowledge_chunk_embedding (chunk_id, embedding)
                        VALUES (:chunkId, CAST(:embeddingVector AS vector))
                        ON CONFLICT (chunk_id) DO UPDATE SET embedding = CAST(:embeddingVector AS vector)
                        """
                );
                insertQuery.setParameter("chunkId", chunk.getId());
                insertQuery.setParameter("embeddingVector", vectorString);
                insertQuery.executeUpdate();
            } catch (Exception e) {
                // Логирование можно добавить позже
            }
        }
    }

    private record ScoredChunk(KnowledgeChunk chunk, double score) {
    }

    private String normalizeFilter(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value;
    }
}


