# SUF Bot Backend

Backend для чат-бота системы управления финансами (СУФ) с интеграцией локальной LLM (Gemma3-12B через Ollama) и базой знаний.

## Структура проекта

```
sufBot/
├── src/                    # Spring Boot backend (основное приложение)
├── telegram-bot/          # Telegram-бот (отдельный сервис) ⬅️ ЗДЕСЬ
├── docker-compose.yml     # Docker Compose для всего стека
├── Dockerfile             # Dockerfile для backend
└── README.md             # Этот файл
```

## Быстрый старт

### 1. Запуск Backend

```bash
# Убедись, что Ollama запущен локально
ollama serve

# Установи модель эмбеддингов
ollama pull nomic-embed-text

# Запуск в Docker
docker compose up --build
```

### 2. Проверка работы

- **Swagger UI**: http://localhost:8080/swagger-ui.html
- **Health check**: http://localhost:8080/actuator/health
- **API Docs**: http://localhost:8080/v3/api-docs

### 3. Создание Telegram-бота

Перейди в папку `telegram-bot/` и следуй инструкциям в `telegram-bot/README.md`:

```bash
cd telegram-bot
# Выбери язык (Python/Java/Node.js)
# Создай проект
# Интегрируй с backend через REST API
```

## Основные возможности Backend

- ✅ REST API для чата с LLM (Gemma3-12B)
- ✅ Управление базой знаний (документы, чанки)
- ✅ Гибридный поиск (векторный + полнотекстовый через pgvector)
- ✅ Переранжировка результатов через LLM
- ✅ Swagger UI для тестирования API
- ✅ HTTP Basic Authentication
- ✅ Логирование диалогов

## Технологии

- **Backend**: Spring Boot 3.3.4, Java 17
- **База данных**: PostgreSQL 15 + pgvector
- **Миграции**: Flyway
- **LLM**: Ollama (Gemma3-12B, nomic-embed-text)
- **Документация**: Swagger/OpenAPI 3

## Документация

- [CHECKLIST.md](CHECKLIST.md) - Чеклист для проверки перед запуском
- [telegram-bot/README.md](telegram-bot/README.md) - Инструкции по созданию Telegram-бота
- [telegram-bot/INTEGRATION.md](telegram-bot/INTEGRATION.md) - Детали интеграции с backend

## API Endpoints

### Чат
- `POST /api/chat` - Отправить сообщение чат-боту

### База знаний
- `POST /api/kb/documents` - Создать документ
- `POST /api/kb/documents/upload` - Загрузить файл
- `GET /api/kb/documents` - Список документов
- `GET /api/kb/documents/{id}/chunks` - Чанки документа

## Аутентификация

По умолчанию используется HTTP Basic Authentication:
- Username: `admin`
- Password: `admin`

## Переменные окружения

```bash
# Backend
SPRING_PROFILES_ACTIVE=postgres
SPRING_DATASOURCE_URL=jdbc:postgresql://db:5432/sufbot
SPRING_DATASOURCE_USERNAME=sufbot
SPRING_DATASOURCE_PASSWORD=sufbot
OLLAMA_BASE_URL=http://host.docker.internal:11434

# Telegram Bot (в папке telegram-bot/)
BACKEND_URL=http://localhost:8080
BACKEND_USERNAME=admin
BACKEND_PASSWORD=admin
TELEGRAM_BOT_TOKEN=your_token_here
```

## Разработка

### Локальная разработка (без Docker)

```bash
# Запуск с H2 (in-memory БД)
mvn spring-boot:run

# Запуск с PostgreSQL
mvn spring-boot:run -Dspring-boot.run.profiles=postgres
```

### Сборка

```bash
mvn clean package
```

## Лицензия

Proprietary

