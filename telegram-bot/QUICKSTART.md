# Быстрый старт Telegram-бота

## За 5 минут до запуска

### 1. Установка зависимостей

```bash
cd telegram-bot
pip install -r requirements.txt
```

### 2. Создание конфигурации

Создай файл `.env`:

```bash
# Windows PowerShell
Copy-Item env.example .env

# Linux/Mac
cp env.example .env
```

Открой `.env` и заполни `TELEGRAM_BOT_TOKEN`:

```env
TELEGRAM_BOT_TOKEN=1234567890:ABCdefGHIjklMNOpqrsTUVwxyz
```

### 3. Получение токена бота

1. Открой Telegram
2. Найди [@BotFather](https://t.me/BotFather)
3. Отправь `/newbot`
4. Следуй инструкциям
5. Скопируй токен в `.env`

### 4. Запуск backend

Убедись, что backend запущен:

```bash
# В корне проекта
docker compose up -d app db
```

Или локально:
```bash
mvn spring-boot:run
```

### 5. Запуск бота

```bash
python src/main.py
```

Готово! 🎉 Бот должен ответить на `/start` в Telegram.

## Проверка работы

1. Открой Telegram
2. Найди своего бота
3. Отправь `/start`
4. Отправь текстовое сообщение - должен прийти ответ от LLM
5. Отправь `.txt` файл - должен загрузиться в базу знаний

## Проблемы?

### Бот не отвечает
- Проверь токен в `.env`
- Проверь, что бот запущен (нет ошибок в консоли)

### Ошибка подключения к backend
- Проверь, что backend запущен: `curl http://localhost:8080/actuator/health`
- Проверь `BACKEND_URL` в `.env`

### Ошибка импорта модулей
- Убедись, что установлены зависимости: `pip install -r requirements.txt`

