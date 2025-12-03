package com.otr.suf.bot.controller;

import com.otr.suf.bot.model.kb.CreateDocumentRequest;
import com.otr.suf.bot.model.kb.KnowledgeChunkDto;
import com.otr.suf.bot.model.kb.KnowledgeDocumentDto;
import com.otr.suf.bot.service.KnowledgeService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.data.domain.Page;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

/**
 * REST-API для управления базой знаний.
 * На первом этапе:
 *  - создание документа с текстом,
 *  - автоматическое разбиение на чанки,
 *  - просмотр списка документов и чанков.
 */
@RestController
@RequestMapping("/api/kb/documents")
@Tag(name = "Knowledge Base API", description = "API для управления базой знаний (документы и чанки)")
@SecurityRequirement(name = "basicAuth")
public class KnowledgeController {

    private final KnowledgeService knowledgeService;

    public KnowledgeController(KnowledgeService knowledgeService) {
        this.knowledgeService = knowledgeService;
    }

    /**
     * Создать документ с текстом, который будет разбит на чанки.
     */
    @Operation(
            summary = "Создать документ базы знаний",
            description = "Создаёт новый документ в базе знаний. Текст автоматически разбивается на чанки (~1000 символов), " +
                    "для каждого чанка генерируется эмбеддинг через Ollama и сохраняется в pgvector."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Документ успешно создан",
                    content = @Content(schema = @Schema(implementation = KnowledgeDocumentDto.class))),
            @ApiResponse(responseCode = "401", description = "Не авторизован"),
            @ApiResponse(responseCode = "400", description = "Неверный формат запроса")
    })
    @PostMapping
    public ResponseEntity<KnowledgeDocumentDto> createDocument(@RequestBody CreateDocumentRequest request) {
        KnowledgeDocumentDto dto = knowledgeService.createDocumentWithChunks(request);
        return ResponseEntity.ok(dto);
    }

    /**
     * Загрузка текстового файла как документа базы знаний.
     * Подходит, чтобы Telegram-бот скачал файл от пользователя и передал его сюда.
     */
    @Operation(
            summary = "Загрузить текстовый файл как документ",
            description = "Загружает текстовый файл и создаёт из него документ базы знаний. " +
                    "Файл читается как UTF-8 текст, автоматически разбивается на чанки и обрабатывается так же, как при создании через JSON."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Файл успешно загружен и обработан",
                    content = @Content(schema = @Schema(implementation = KnowledgeDocumentDto.class))),
            @ApiResponse(responseCode = "401", description = "Не авторизован"),
            @ApiResponse(responseCode = "400", description = "Ошибка чтения файла")
    })
    @PostMapping(path = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<KnowledgeDocumentDto> uploadDocument(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "title", required = false) String title,
            @RequestParam(value = "encoding", required = false) String encoding,
            @RequestParam(value = "delimiter", required = false) String delimiter,
            @RequestParam(value = "language", required = false) String language,
            @RequestParam(value = "version", required = false) String version,
            @RequestParam(value = "type", required = false) String documentType
    ) throws IOException {
        String resolvedTitle = (title != null && !title.isBlank())
                ? title
                : (file.getOriginalFilename() != null ? file.getOriginalFilename() : "Без названия");

        String charsetName = (encoding != null && !encoding.isBlank())
                ? encoding
                : StandardCharsets.UTF_8.name();

        String content = new String(file.getBytes(), java.nio.charset.Charset.forName(charsetName));

        CreateDocumentRequest request = new CreateDocumentRequest();
        request.setTitle(resolvedTitle);
        request.setContent(content);
        if (language != null && !language.isBlank()) {
            request.setLanguage(language);
        }
        if (version != null && !version.isBlank()) {
            request.setVersion(version);
        }
        if (documentType != null && !documentType.isBlank()) {
            request.setDocumentType(documentType);
        }
        if (delimiter != null && !delimiter.isBlank()) {
            request.setChunkSeparator(delimiter);
        }

        KnowledgeDocumentDto dto = knowledgeService.createDocumentWithChunks(request);
        return ResponseEntity.ok(dto);
    }

    /**
     * Получить список всех документов базы знаний.
     */
    @Operation(
            summary = "Получить список всех документов",
            description = "Возвращает список всех документов в базе знаний с их метаданными (ID, название, дата создания и т.д.)."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Список документов успешно получен"),
            @ApiResponse(responseCode = "401", description = "Не авторизован")
    })
    @GetMapping
    public ResponseEntity<Page<KnowledgeDocumentDto>> listDocuments(
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "20") int size,
            @RequestParam(name = "language", required = false) String language,
            @RequestParam(name = "type", required = false) String documentType,
            @RequestParam(name = "version", required = false) String version
    ) {
        return ResponseEntity.ok(knowledgeService.listDocuments(language, documentType, version, page, size));
    }

    /**
     * Получить один документ по id.
     */
    @Operation(
            summary = "Получить документ по id",
            description = "Возвращает один документ базы знаний по его идентификатору."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Документ найден",
                    content = @Content(schema = @Schema(implementation = KnowledgeDocumentDto.class))),
            @ApiResponse(responseCode = "401", description = "Не авторизован"),
            @ApiResponse(responseCode = "404", description = "Документ не найден")
    })
    @GetMapping("/{id}")
    public ResponseEntity<KnowledgeDocumentDto> getDocument(@PathVariable("id") Long id) {
        return ResponseEntity.ok(knowledgeService.getDocument(id));
    }

    /**
     * Удалить документ и все его чанки.
     */
    @Operation(
            summary = "Удалить документ",
            description = "Удаляет документ и все связанные с ним чанки из базы знаний."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "204", description = "Документ успешно удалён"),
            @ApiResponse(responseCode = "401", description = "Не авторизован"),
            @ApiResponse(responseCode = "404", description = "Документ не найден")
    })
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteDocument(@PathVariable("id") Long id) {
        knowledgeService.deleteDocument(id);
        return ResponseEntity.noContent().build();
    }

    /**
     * Получить все чанки по документу.
     */
    @Operation(
            summary = "Получить чанки документа",
            description = "Возвращает все чанки указанного документа, отсортированные по индексу."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Список чанков успешно получен"),
            @ApiResponse(responseCode = "401", description = "Не авторизован"),
            @ApiResponse(responseCode = "404", description = "Документ не найден")
    })
    @GetMapping("/{id}/chunks")
    public ResponseEntity<Page<KnowledgeChunkDto>> getDocumentChunks(
            @PathVariable("id") Long id,
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "50") int size
    ) {
        return ResponseEntity.ok(knowledgeService.getDocumentChunks(id, page, size));
    }

    /**
     * Обновить содержимое чанка.
     */
    @Operation(
            summary = "Обновить чанк",
            description = "Обновляет содержимое чанка документа базы знаний и пересчитывает его эмбеддинг."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Чанк успешно обновлён",
                    content = @Content(schema = @Schema(implementation = KnowledgeChunkDto.class))),
            @ApiResponse(responseCode = "401", description = "Не авторизован"),
            @ApiResponse(responseCode = "404", description = "Чанк не найден")
    })
    @PutMapping("/chunks/{chunkId}")
    public ResponseEntity<KnowledgeChunkDto> updateChunk(
            @PathVariable("chunkId") Long chunkId,
            @RequestBody KnowledgeChunkDto request
    ) {
        KnowledgeChunkDto updated = knowledgeService.updateChunkContent(chunkId, request.getContent());
        return ResponseEntity.ok(updated);
    }

    /**
     * Удалить чанк.
     */
    @Operation(
            summary = "Удалить чанк",
            description = "Удаляет один чанк документа. Связанные векторные данные удаляются каскадно на уровне БД."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "204", description = "Чанк успешно удалён"),
            @ApiResponse(responseCode = "401", description = "Не авторизован"),
            @ApiResponse(responseCode = "404", description = "Чанк не найден")
    })
    @DeleteMapping("/chunks/{chunkId}")
    public ResponseEntity<Void> deleteChunk(@PathVariable("chunkId") Long chunkId) {
        knowledgeService.deleteChunk(chunkId);
        return ResponseEntity.noContent().build();
    }
}


