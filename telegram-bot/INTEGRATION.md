# Интеграция Telegram Bot с Backend

## Схема взаимодействия

```
┌─────────────┐         ┌──────────────┐         ┌─────────────┐
│   User      │────────▶│ Telegram Bot │────────▶│   Backend   │
│  (Telegram) │         │   Service    │         │   (Spring)  │
└─────────────┘         └──────────────┘         └─────────────┘
                              │                         │
                              │                         ▼
                              │                  ┌─────────────┐
                              │                  │   Ollama    │
                              │                  │  (Gemma3)   │
                              │                  └─────────────┘
                              │                         │
                              │                         ▼
                              │                  ┌─────────────┐
                              │                  │ PostgreSQL  │
                              │                  │  (pgvector)  │
                              │                  └─────────────┘
                              │
                              ▼
                        ┌─────────────┐
                        │   Logs      │
                        └─────────────┘
```

## API Endpoints для использования

### 1. POST /api/chat

**Запрос:**
```json
{
  "userId": "123456789",
  "message": "Как создать отчет?"
}
```

**Ответ:**
```json
{
  "answer": "Для создания отчета вам нужно..."
}
```

**Обработка в боте:**
- `userId` = `update.message.chat.id` (Telegram chat ID)
- `message` = `update.message.text`
- При ошибке: отправить пользователю сообщение "Извините, произошла ошибка. Попробуйте позже."

### 2. POST /api/kb/documents/upload

**Запрос:**
- `multipart/form-data`
- `file`: файл (текстовый)
- `title`: опционально

**Ответ:**
```json
{
  "id": 1,
  "title": "Название",
  "sourcePath": null,
  "createdAt": "2024-12-02T..."
}
```

**Обработка в боте:**
- При получении `update.message.document`:
  1. Скачать файл через `bot.getFile(file_id)`
  2. Проверить расширение (`.txt`, `.md`, `.doc` и т.д.)
  3. Отправить в backend через multipart/form-data
  4. При успехе: "Документ успешно добавлен в базу знаний!"
  5. При ошибке: "Не удалось загрузить документ: {ошибка}"

## Примеры кода

### Python (python-telegram-bot)

```python
import os
import requests
from telegram import Update
from telegram.ext import Application, CommandHandler, MessageHandler, filters

BACKEND_URL = os.getenv("BACKEND_URL", "http://localhost:8080")
BACKEND_AUTH = (os.getenv("BACKEND_USERNAME", "admin"), 
                os.getenv("BACKEND_PASSWORD", "admin"))

async def handle_message(update: Update, context):
    user_id = str(update.message.chat.id)
    message_text = update.message.text
    
    # Отправляем запрос в backend
    response = requests.post(
        f"{BACKEND_URL}/api/chat",
        json={"userId": user_id, "message": message_text},
        auth=BACKEND_AUTH,
        timeout=30
    )
    
    if response.status_code == 200:
        answer = response.json()["answer"]
        await update.message.reply_text(answer)
    else:
        await update.message.reply_text("Извините, произошла ошибка.")

async def handle_document(update: Update, context):
    # Реализация загрузки документа
    pass

def main():
    token = os.getenv("TELEGRAM_BOT_TOKEN")
    app = Application.builder().token(token).build()
    
    app.add_handler(MessageHandler(filters.TEXT & ~filters.COMMAND, handle_message))
    app.add_handler(MessageHandler(filters.Document.ALL, handle_document))
    
    app.run_polling()

if __name__ == "__main__":
    main()
```

### Java (TelegramBots)

```java
// Пример структуры
public class SufBot extends TelegramLongPollingBot {
    private final String backendUrl = System.getenv("BACKEND_URL");
    private final String backendUsername = System.getenv("BACKEND_USERNAME");
    private final String backendPassword = System.getenv("BACKEND_PASSWORD");
    
    @Override
    public void onUpdateReceived(Update update) {
        if (update.hasMessage()) {
            Message message = update.getMessage();
            if (message.hasText()) {
                handleTextMessage(message);
            } else if (message.hasDocument()) {
                handleDocument(message);
            }
        }
    }
    
    private void handleTextMessage(Message message) {
        // Отправка в /api/chat
    }
    
    private void handleDocument(Message message) {
        // Загрузка в /api/kb/documents/upload
    }
}
```

## Обработка ошибок

### Таймауты
- Backend может долго отвечать (генерация через LLM)
- Рекомендуемый timeout: 60-120 секунд
- Показывать пользователю: "Обрабатываю запрос, подождите..."

### Ошибки сети
- Retry логика (3 попытки с экспоненциальной задержкой)
- Fallback сообщение: "Сервис временно недоступен"

### Ошибки от backend
- 401: "Ошибка аутентификации" (проблема конфигурации)
- 400: "Неверный запрос" (логировать детали)
- 500: "Внутренняя ошибка сервера" (уведомить админа)

## Логирование

Рекомендуется логировать:
- Входящие сообщения (userId, текст)
- Запросы к backend (URL, статус, время ответа)
- Ошибки (с полным стеком)
- Загруженные документы (userId, filename, documentId)

## Безопасность

1. **Токен бота:** хранить в переменных окружения, не коммитить в git
2. **Backend credentials:** также в env переменных
3. **Валидация:** проверять размер файлов (макс 20MB для Telegram)
4. **Rate limiting:** ограничить количество запросов от одного пользователя

