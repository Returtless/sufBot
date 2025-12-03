# Исправление проблемы с Python 3.13

Если у тебя Python 3.13 и возникает ошибка `AttributeError: 'Updater' object has no attribute '_Updater__polling_cleanup_cb'`, выполни следующие шаги:

## Решение 1: Обновить библиотеку

```bash
cd telegram-bot
pip install --upgrade python-telegram-bot
```

Или явно установи последнюю версию:

```bash
pip install python-telegram-bot==21.0.1
```

## Решение 2: Использовать Python 3.11 или 3.12

Python 3.13 очень новый, и некоторые библиотеки могут иметь проблемы совместимости.

### Создать виртуальное окружение с Python 3.11/3.12:

```bash
# Если у тебя установлен pyenv или другой менеджер версий Python
pyenv install 3.11.9
pyenv local 3.11.9

# Или используй venv с конкретной версией Python
python3.11 -m venv venv
source venv/bin/activate  # Linux/Mac
# или
venv\Scripts\activate  # Windows

pip install -r requirements.txt
```

## Решение 3: Проверить версию библиотеки

```bash
pip show python-telegram-bot
```

Должна быть версия 21.0.1 или выше.

## Решение 4: Переустановить все зависимости

```bash
cd telegram-bot
pip uninstall python-telegram-bot -y
pip install python-telegram-bot==21.0.1
pip install -r requirements.txt
```

## Проверка

После исправления запусти:

```bash
python src/main.py
```

Должно появиться:
```
2025-12-02 ... - __main__ - INFO - Запуск Telegram бота...
2025-12-02 ... - __main__ - INFO - Backend URL: http://localhost:8080
2025-12-02 ... - __main__ - INFO - Бот запущен и готов к работе!
```

Если проблема остаётся, попробуй использовать Python 3.11 или 3.12.

