# Чеклист для проверки перед запуском в Docker

## ✅ Проверка кода
- [x] Проект компилируется без ошибок
- [x] Все зависимости указаны в pom.xml
- [x] Структура проекта корректна

## 📋 Миграции Flyway (порядок важен!)
1. ✅ V1__init_schema.sql - базовая схема (users, chat_message_log, knowledge_document, knowledge_chunk)
2. ✅ V2__embeddings.sql - создаёт таблицу knowledge_chunk_embedding с JSON (временная)
3. ✅ V3__document_metadata.sql - добавляет поля language, version, document_type
4. ✅ V4__pgvector.sql - удаляет старую таблицу, создаёт новую с pgvector

## 🐳 Docker конфигурация
- [x] Dockerfile настроен на Java 17
- [x] docker-compose.yml использует образ pgvector/pgvector:pg15
- [x] Переменные окружения настроены

## 🔧 Перед запуском в Docker

### 1. Убедись, что Ollama запущен локально:
```bash
ollama serve
```

### 2. Установи модель эмбеддингов (если ещё не установлена):
```bash
ollama pull nomic-embed-text
```

### 3. Проверь, что порт 11434 доступен:
```bash
curl http://localhost:11434/api/tags
```

### 4. Запуск в Docker:
```bash
docker compose up --build
```

## 🧪 После запуска проверь:

### 1. Health check:
```bash
curl http://localhost:8080/actuator/health
```

### 2. Swagger UI:
```bash
# Открой в браузере: http://localhost:8080/swagger-ui.html
# Или: http://localhost:8080/swagger-ui/index.html
# 
# Для авторизации в Swagger UI используй:
# - Username: admin
# - Password: admin
# 
# API документация доступна по адресу: http://localhost:8080/v3/api-docs
```

### 3. Тест создания документа:
```bash
curl -u admin:admin \
  -H "Content-Type: application/json" \
  -X POST http://localhost:8080/api/kb/documents \
  -d '{"title":"Тест","content":"Это тестовый документ для проверки работы системы."}'
```

### 4. Тест чата:
```bash
curl -u admin:admin \
  -H "Content-Type: application/json" \
  -X POST http://localhost:8080/api/chat \
  -d '{"userId":"test-123","message":"Привет"}'
```

### 5. Проверка логов:
```bash
docker compose logs app
docker compose logs db
```

## ⚠️ Возможные проблемы:

1. **Ошибка подключения к Ollama**: 
   - Проверь, что Ollama запущен на хосте
   - В Docker используй `host.docker.internal:11434` (уже настроено)

2. **Ошибка миграций Flyway**:
   - Проверь логи: `docker compose logs app | grep flyway`
   - Убедись, что расширение pgvector установлено в PostgreSQL

3. **Ошибка компиляции в Docker**:
   - Проверь, что Maven может скачать зависимости
   - Попробуй: `docker compose build --no-cache`

4. **База данных не поднимается**:
   - Проверь логи: `docker compose logs db`
   - Убедись, что порт 5432 свободен

## 📝 Полезные команды:

```bash
# Остановить контейнеры
docker compose down

# Остановить и удалить volumes (ОСТОРОЖНО: удалит данные!)
docker compose down -v

# Пересобрать образы
docker compose build --no-cache

# Просмотр логов в реальном времени
docker compose logs -f app

# Подключиться к PostgreSQL
docker compose exec db psql -U sufbot -d sufbot
```

