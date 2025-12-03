# Telegram Bot для SUF Bot Backend

Отдельный сервис Telegram-бота на Python, который интегрируется с основным бэкендом через REST API.

## Требования

- Python 3.10 или выше
- Telegram Bot Token (получить у [@BotFather](https://t.me/BotFather))
- Запущенный backend (http://localhost:8080 или другой URL)

## Установка

### 1. Установи зависимости

```bash
cd telegram-bot
pip install -r requirements.txt
```

Или с использованием виртуального окружения (рекомендуется):

```bash
cd telegram-bot
python -m venv venv

# Windows
venv\Scripts\activate

# Linux/Mac
source venv/bin/activate

pip install -r requirements.txt
```

### 2. Настрой переменные окружения

Создай файл `.env` на основе `env.example`:

```bash
# Windows (PowerShell)
Copy-Item env.example .env

# Linux/Mac
cp env.example .env
```

Отредактируй `.env`:

```env
BACKEND_URL=http://localhost:8080
BACKEND_USERNAME=admin
BACKEND_PASSWORD=admin
TELEGRAM_BOT_TOKEN=your_bot_token_here
BACKEND_TIMEOUT=120
```

### 3. Получи токен бота

1. Найди [@BotFather](https://t.me/BotFather) в Telegram
2. Отправь команду `/newbot`
3. Следуй инструкциям
4. Скопируй полученный токен в `.env` файл

## Запуск

```bash
python src/main.py
```

Или если используешь виртуальное окружение:

```bash
# Активируй виртуальное окружение (если ещё не активировано)
# Windows: venv\Scripts\activate
# Linux/Mac: source venv/bin/activate

python src/main.py
```

## Функционал

### Команды бота

- `/start` - Начать работу с ботом
- `/help` - Показать справку

### Обработка сообщений

- **Текстовые сообщения**: отправляются в backend через `/api/chat` и возвращается ответ от LLM
- **Документы**: текстовые файлы (`.txt`, `.md`) загружаются в базу знаний через `/api/kb/documents/upload`

## Структура проекта

```
telegram-bot/
├── src/
│   └── main.py           # Основной файл бота
├── requirements.txt      # Зависимости Python
├── .env.example         # Пример конфигурации
├── .env                 # Твоя конфигурация (не коммитится)
├── .gitignore          # Игнорируемые файлы
├── README.md           # Этот файл
└── INTEGRATION.md      # Детали интеграции с backend
```

## Интеграция с Backend

Бот обращается к следующим endpoint-ам:

### POST /api/chat

Отправка сообщения пользователя:

```json
{
  "userId": "123456789",
  "message": "Как создать отчет?"
}
```

Ответ:
```json
{
  "answer": "Для создания отчета вам нужно..."
}
```

### POST /api/kb/documents/upload

Загрузка документа (multipart/form-data):
- `file`: файл
- `title`: опциональное название

Ответ:
```json
{
  "id": 1,
  "title": "Название",
  "sourcePath": null,
  "createdAt": "2024-12-02T..."
}
```

Подробнее см. [INTEGRATION.md](INTEGRATION.md)

## Обработка ошибок

- **Таймауты**: при долгом ответе backend показывается сообщение об ошибке
- **Ошибки сети**: автоматическая обработка с понятными сообщениями пользователю
- **Ошибки backend**: логируются с полным стеком для отладки

## Логирование

Бот логирует:
- Входящие сообщения (userId, текст)
- Запросы к backend (URL, статус, время ответа)
- Ошибки (с полным стеком)
- Загруженные документы (userId, filename, documentId)

Логи выводятся в консоль в формате:
```
2024-12-02 10:00:00 - __main__ - INFO - Получено сообщение от пользователя 123456789: Привет...
```

## Разработка

### Добавление новых команд

Добавь обработчик в `main()`:

```python
async def my_command(update: Update, context: ContextTypes.DEFAULT_TYPE):
    await update.message.reply_text("Ответ на команду")

# В main():
application.add_handler(CommandHandler("mycommand", my_command))
```

### Добавление обработки других типов сообщений

```python
# Обработка фото
async def handle_photo(update: Update, context: ContextTypes.DEFAULT_TYPE):
    # Твоя логика
    pass

application.add_handler(MessageHandler(filters.PHOTO, handle_photo))
```

## Docker (опционально)

Можно добавить в основной `docker-compose.yml`:

```yaml
telegram-bot:
  build: ./telegram-bot
  container_name: sufbot-telegram
  depends_on:
    - app
  environment:
    BACKEND_URL: http://app:8080
    BACKEND_USERNAME: admin
    BACKEND_PASSWORD: admin
    TELEGRAM_BOT_TOKEN: ${TELEGRAM_BOT_TOKEN}
  restart: unless-stopped
```

## Troubleshooting

### Бот не отвечает

1. Проверь, что токен правильный в `.env`
2. Проверь, что backend запущен и доступен по `BACKEND_URL`
3. Проверь логи на наличие ошибок

### Ошибка подключения к backend

1. Убедись, что backend запущен: `curl http://localhost:8080/actuator/health`
2. Проверь `BACKEND_URL` в `.env`
3. Если backend в Docker, используй `http://app:8080` (имя сервиса)

### Документы не загружаются

1. Проверь формат файла (только `.txt`, `.md`)
2. Проверь размер файла (макс 10MB)
3. Проверь логи backend на наличие ошибок

## Лицензия

Proprietary
