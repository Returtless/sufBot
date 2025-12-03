#!/usr/bin/env python3
"""
Telegram Bot для SUF Bot Backend.

Интегрируется с Spring Boot backend через REST API.
"""

import os
import logging
from typing import Optional, List, Dict
from dotenv import load_dotenv
from telegram import Update, ReplyKeyboardMarkup, KeyboardButton
from telegram.ext import (
    Application,
    CommandHandler,
    MessageHandler,
    filters,
    ContextTypes,
)
import requests
from requests.auth import HTTPBasicAuth

# Загружаем переменные окружения
load_dotenv()

# Настройка логирования
logging.basicConfig(
    format='%(asctime)s - %(name)s - %(levelname)s - %(message)s',
    level=logging.INFO
)
logger = logging.getLogger(__name__)

# Конфигурация
BACKEND_URL = os.getenv("BACKEND_URL", "http://localhost:8080")
BACKEND_USERNAME = os.getenv("BACKEND_USERNAME", "admin")
BACKEND_PASSWORD = os.getenv("BACKEND_PASSWORD", "admin")
BACKEND_TIMEOUT = int(os.getenv("BACKEND_TIMEOUT", "120"))
TELEGRAM_BOT_TOKEN = os.getenv("TELEGRAM_BOT_TOKEN")
KB_ADMIN_USERNAMES = {
    u.strip().lower()
    for u in os.getenv("KB_ADMIN_USERNAMES", "").split(",")
    if u.strip()
}
KB_UPLOAD_ENCODING = os.getenv("KB_UPLOAD_ENCODING", "windows-1251")
KB_UPLOAD_DELIMITER = os.getenv("KB_UPLOAD_DELIMITER", "").strip() or None

if not TELEGRAM_BOT_TOKEN:
    raise ValueError("TELEGRAM_BOT_TOKEN не установлен! Установите переменную окружения или создайте .env файл.")

logger.info(f"KB admin usernames (from env KB_ADMIN_USERNAMES): {KB_ADMIN_USERNAMES}")


class BackendClient:
    """Клиент для взаимодействия с backend API."""

    def __init__(
        self,
        base_url: str,
        username: str,
        password: str,
        timeout: int = 120,
        upload_encoding: Optional[str] = None,
        upload_delimiter: Optional[str] = None,
    ):
        self.base_url = base_url.rstrip('/')
        self.auth = HTTPBasicAuth(username, password)
        self.timeout = timeout
        self.upload_encoding = upload_encoding
        self.upload_delimiter = upload_delimiter

    def send_message(self, user_id: str, message: str) -> Optional[str]:
        """
        Отправляет сообщение пользователя в backend и получает ответ.

        Args:
            user_id: ID пользователя Telegram (chat.id)
            message: Текст сообщения

        Returns:
            Ответ от чат-бота или None в случае ошибки
        """
        try:
            url = f"{self.base_url}/api/chat"
            payload = {
                "userId": user_id,
                "message": message
            }

            logger.info(f"Отправка запроса в backend: {url}, userId={user_id}")

            response = requests.post(
                url,
                json=payload,
                auth=self.auth,
                timeout=self.timeout
            )

            if response.status_code == 200:
                data = response.json()
                return data.get("answer", "Не получен ответ от бота")
            else:
                logger.error(f"Ошибка backend: {response.status_code} - {response.text}")
                return None

        except requests.exceptions.Timeout:
            logger.error("Таймаут при запросе к backend")
            return None
        except requests.exceptions.ConnectionError:
            logger.error("Ошибка подключения к backend")
            return None
        except Exception as e:
            logger.error(f"Неожиданная ошибка: {e}", exc_info=True)
            return None

    def upload_document(
        self,
        user_id: str,
        file_content: bytes,
        filename: str,
        title: Optional[str] = None,
        encoding: Optional[str] = None,
        delimiter: Optional[str] = None,
    ) -> Optional[dict]:
        """
        Загружает документ в базу знаний через backend.

        Args:
            user_id: ID пользователя Telegram
            file_content: Содержимое файла
            filename: Имя файла
            title: Опциональное название документа

        Returns:
            Данные созданного документа или None в случае ошибки
        """
        try:
            url = f"{self.base_url}/api/kb/documents/upload"

            files = {
                "file": (filename, file_content, "text/plain")
            }
            data: Dict[str, str] = {}
            if title:
                data["title"] = title

            effective_encoding = encoding or self.upload_encoding
            effective_delimiter = delimiter or self.upload_delimiter
            if effective_encoding:
                data["encoding"] = effective_encoding
            if effective_delimiter:
                data["delimiter"] = effective_delimiter

            logger.info(f"Загрузка документа в backend: {url}, filename={filename}")

            response = requests.post(
                url,
                files=files,
                data=data,
                auth=self.auth,
                timeout=self.timeout
            )

            if response.status_code == 200:
                return response.json()
            else:
                logger.error(f"Ошибка загрузки документа: {response.status_code} - {response.text}")
                return None

        except requests.exceptions.Timeout:
            logger.error("Таймаут при загрузке документа")
            return None

    def list_documents(
        self,
        page: int = 0,
        size: int = 20,
        language: Optional[str] = None,
        document_type: Optional[str] = None,
        version: Optional[str] = None,
    ) -> Optional[dict]:
        """Запрашивает список документов с пагинацией и фильтрами."""
        try:
            url = f"{self.base_url}/api/kb/documents"
            params: Dict[str, str] = {
                "page": str(page),
                "size": str(size),
            }
            if language:
                params["language"] = language
            if document_type:
                params["type"] = document_type
            if version:
                params["version"] = version

            logger.info(f"Запрос документов: {url} params={params}")
            response = requests.get(
                url,
                params=params,
                auth=self.auth,
                timeout=self.timeout,
            )
            if response.status_code == 200:
                return response.json()
            logger.error(f"Ошибка получения документов: {response.status_code} - {response.text}")
            return None
        except Exception as e:
            logger.error(f"Ошибка list_documents: {e}", exc_info=True)
            return None

    def get_document_chunks(
        self,
        document_id: int,
        page: int = 0,
        size: int = 50,
    ) -> Optional[dict]:
        """Запрашивает чанки документа с пагинацией."""
        try:
            url = f"{self.base_url}/api/kb/documents/{document_id}/chunks"
            params = {"page": str(page), "size": str(size)}
            logger.info(f"Запрос чанков: {url} params={params}")
            response = requests.get(
                url,
                params=params,
                auth=self.auth,
                timeout=self.timeout,
            )
            if response.status_code == 200:
                return response.json()
            logger.error(f"Ошибка получения чанков: {response.status_code} - {response.text}")
            return None
        except Exception as e:
            logger.error(f"Ошибка get_document_chunks: {e}", exc_info=True)
            return None

    def delete_document(self, document_id: int) -> bool:
        """Удаляет документ по id."""
        try:
            url = f"{self.base_url}/api/kb/documents/{document_id}"
            response = requests.delete(
                url,
                auth=self.auth,
                timeout=self.timeout,
            )
            if response.status_code in (200, 204):
                return True
            logger.error(f"Ошибка удаления документа: {response.status_code} - {response.text}")
            return False
        except Exception as e:
            logger.error(f"Ошибка delete_document: {e}", exc_info=True)
            return False

    def delete_chunk(self, chunk_id: int) -> bool:
        """Удаляет чанк по id."""
        try:
            url = f"{self.base_url}/api/kb/documents/chunks/{chunk_id}"
            response = requests.delete(
                url,
                auth=self.auth,
                timeout=self.timeout,
            )
            if response.status_code in (200, 204):
                return True
            logger.error(f"Ошибка удаления чанка: {response.status_code} - {response.text}")
            return False
        except Exception as e:
            logger.error(f"Ошибка delete_chunk: {e}", exc_info=True)
            return False

    def update_chunk(self, chunk_id: int, new_content: str) -> Optional[dict]:
        """Обновляет содержимое чанка."""
        try:
            url = f"{self.base_url}/api/kb/documents/chunks/{chunk_id}"
            payload = {"content": new_content}
            response = requests.put(
                url,
                json=payload,
                auth=self.auth,
                timeout=self.timeout,
            )
            if response.status_code == 200:
                return response.json()
            logger.error(f"Ошибка обновления чанка: {response.status_code} - {response.text}")
            return None
        except Exception as e:
            logger.error(f"Ошибка update_chunk: {e}", exc_info=True)
            return None
        except requests.exceptions.ConnectionError:
            logger.error("Ошибка подключения к backend при загрузке документа")
            return None
        except Exception as e:
            logger.error(f"Неожиданная ошибка при загрузке документа: {e}", exc_info=True)
            return None


# Глобальный клиент backend
backend_client = BackendClient(
    BACKEND_URL,
    BACKEND_USERNAME,
    BACKEND_PASSWORD,
    BACKEND_TIMEOUT,
    KB_UPLOAD_ENCODING,
    KB_UPLOAD_DELIMITER,
)


def is_kb_admin(update: Update) -> bool:
    """Проверяем, имеет ли пользователь права администратора базы знаний."""
    user = update.effective_user
    username = user.username.lower() if user and user.username else None
    is_admin = username in KB_ADMIN_USERNAMES if username else False
    logger.info(
        "KB admin check: user_id=%s, username=%r, admins=%s, result=%s",
        getattr(user, "id", None),
        username,
        KB_ADMIN_USERNAMES,
        is_admin,
    )
    return is_admin


async def start_command(update: Update, context: ContextTypes.DEFAULT_TYPE):
    """Обработчик команды /start."""
    # Сбрасываем временные состояния мастеров/пагинации
    context.user_data.clear()

    is_admin = is_kb_admin(update)

    welcome_message = (
        "👋 Привет! Я чат-бот для системы управления финансами (СУФ).\n\n"
        "Я могу:\n"
        "• Отвечать на вопросы о системе СУФ\n"
        "• Принимать документы для добавления в базу знаний\n"
    )

    if is_admin:
        welcome_message += (
            "• Управлять базой знаний (документы и чанки)\n\n"
            "Используй кнопки ниже или команды /help и /kb_help для подробностей."
        )
        keyboard = [
            [KeyboardButton("💬 Задать вопрос"), KeyboardButton("📄 Загрузить документ")],
            [KeyboardButton("📂 Документы БЗ"), KeyboardButton("📄 Чанки документа")],
            [KeyboardButton("ℹ️ Помощь"), KeyboardButton("🛠 БЗ команды")],
        ]
    else:
        welcome_message += (
            "\nПросто отправь мне сообщение или текстовый файл (.txt, .md), "
            "или используй кнопки ниже."
        )
        keyboard = [
            [KeyboardButton("💬 Задать вопрос"), KeyboardButton("📄 Загрузить документ")],
            [KeyboardButton("ℹ️ Помощь")],
        ]

    reply_markup = ReplyKeyboardMarkup(keyboard, resize_keyboard=True)
    await update.message.reply_text(welcome_message, reply_markup=reply_markup)


async def help_command(update: Update, context: ContextTypes.DEFAULT_TYPE):
    """Обработчик команды /help."""
    help_message = (
        "📚 Доступные команды:\n\n"
        "/start - Начать работу с ботом\n"
        "/help - Показать эту справку\n\n"
        "Также ты можешь:\n"
        "• Нажать «💬 Задать вопрос» и просто написать свой вопрос\n"
        "• Нажать «📄 Загрузить документ» и отправить текстовый файл (.txt, .md)\n\n"
        "Если ты администратор базы знаний, используй также /kb_help для списка команд управления БЗ."
    )
    await update.message.reply_text(help_message)


async def kb_help_command(update: Update, context: ContextTypes.DEFAULT_TYPE):
    """Справка по командам управления базой знаний (только для админов)."""
    if not is_kb_admin(update):
        await update.message.reply_text("❌ У вас нет прав для управления базой знаний.")
        return

    msg = (
        "🛠 Команды управления базой знаний:\n\n"
        "/kb_docs [page] [size] [lang=ru] [type=MANUAL] [ver=1.0] - Список документов\n"
        "/kb_chunks <document_id> [page] [size] - Список чанков документа\n"
        "/kb_del_doc <document_id> - Удалить документ и его чанки\n"
        "/kb_del_chunk <chunk_id> - Удалить чанк\n"
        "/kb_edit_chunk <chunk_id> <новый текст> - Изменить чанк\n\n"
        "Также доступны кнопки «📂 Документы БЗ» и «📄 Чанки документа» на экране."
    )
    await update.message.reply_text(msg)


async def send_docs_page(update: Update, context: ContextTypes.DEFAULT_TYPE, result: dict):
    """Отправляет одну страницу документов с кнопками навигации."""
    docs = result.get("content", [])
    total_elements = result.get("totalElements", len(docs))
    total_pages = result.get("totalPages", 1)
    number = result.get("number", 0)

    # Обновляем текущую страницу в user_data
    context.user_data["docs_page"] = number

    if not docs:
        await update.message.reply_text("📂 Документов не найдено.")
        return

    lines = [
        f"📂 Документы (страница {number + 1}/{total_pages}, всего {total_elements}):"
    ]
    for d in docs:
        lines.append(
            f"- ID: {d.get('id')} | {d.get('title')} "
            f"[{d.get('language') or 'n/a'} / {d.get('documentType') or 'n/a'} / {d.get('version') or 'n/a'}]"
        )

    # Формируем кнопки выбора документов на странице
    doc_buttons: List[List[KeyboardButton]] = []
    row: List[KeyboardButton] = []
    for d in docs:
        btn = KeyboardButton(f"Док {d.get('id')}")
        row.append(btn)
        if len(row) == 4:
            doc_buttons.append(row)
            row = []
    if row:
        doc_buttons.append(row)

    keyboard = []
    keyboard.extend(doc_buttons)
    keyboard.append([KeyboardButton("◀ Документы"), KeyboardButton("Документы ▶")])
    keyboard.append([KeyboardButton("📄 Чанки документа"), KeyboardButton("🛠 БЗ команды")])
    keyboard.append([KeyboardButton("🏠 Главное меню")])

    await update.message.reply_text(
        "\n".join(lines),
        reply_markup=ReplyKeyboardMarkup(keyboard, resize_keyboard=True),
    )


async def send_chunks_page(update: Update, context: ContextTypes.DEFAULT_TYPE, result: Optional[dict]):
    """Отправляет одну страницу чанков с кнопками навигации."""
    if not result:
        await update.message.reply_text("❌ Не удалось получить список чанков.")
        return

    chunks = result.get("content", [])
    total_elements = result.get("totalElements", len(chunks))
    total_pages = result.get("totalPages", 1)
    number = result.get("number", 0)

    context.user_data["chunks_page"] = number

    document_id = context.user_data.get("chunks_doc_id")

    if not chunks:
        await update.message.reply_text("📄 Чанков не найдено.")
        return

    lines = [
        f"📄 Чанки документа {document_id} (страница {number + 1}/{total_pages}, всего {total_elements}):"
    ]
    for ch in chunks:
        preview = (ch.get("content") or "").strip().replace("\n", " ")
        if len(preview) > 200:
            preview = preview[:200] + "..."
        lines.append(f"- ID: {ch.get('id')} | idx={ch.get('chunkIndex')} | {preview}")

    keyboard = [
        [KeyboardButton("◀ Чанки"), KeyboardButton("Чанки ▶")],
        [KeyboardButton("📂 Документы БЗ"), KeyboardButton("🛠 БЗ команды")],
        [KeyboardButton("🏠 Главное меню")],
    ]

    await update.message.reply_text(
        "\n".join(lines),
        reply_markup=ReplyKeyboardMarkup(keyboard, resize_keyboard=True),
    )


async def handle_text_message(update: Update, context: ContextTypes.DEFAULT_TYPE):
    """Обработчик текстовых сообщений."""
    user_id = str(update.message.chat.id)
    message_text = update.message.text

    logger.info(f"Получено сообщение от пользователя {user_id}: {message_text[:50]}...")

    user_data = context.user_data

    # Шаги мастера загрузки документа (кодировка / делитель)
    upload_step = user_data.get("upload_step")
    if upload_step:
        text = message_text.strip()

        # Отмена загрузки
        if text.lower() in {"отмена", "cancel"}:
            user_data.pop("upload_step", None)
            user_data.pop("pending_upload", None)
            user_data.pop("upload_encoding", None)
            user_data.pop("upload_delimiter", None)
            await update.message.reply_text("❌ Загрузка документа отменена.")
            return

        if upload_step == "ask_encoding":
            # Пользователь выбрал кодировку кнопкой или ввёл вручную
            if text.upper() in {"UTF-8", "UTF8"}:
                user_data["upload_encoding"] = "UTF-8"
            elif text.upper() in {"WINDOWS-1251", "CP1251"}:
                user_data["upload_encoding"] = "windows-1251"
            else:
                # Считаем, что пользователь ввёл имя кодировки сам
                user_data["upload_encoding"] = text

            user_data["upload_step"] = "ask_delimiter"
            await update.message.reply_text(
                "✂ Укажи строку-разделитель чанков (например, '### SECTION_START')\n"
                "или отправь 'нет', чтобы делить только по длине."
            )
            return

        if upload_step == "ask_delimiter":
            delimiter = None
            if text.lower() not in {"нет", "no", "none"}:
                delimiter = text

            pending = user_data.get("pending_upload")
            if not pending:
                await update.message.reply_text("❌ Нет ожидающего загрузки файла. Отправь файл ещё раз.")
                user_data.pop("upload_step", None)
                return

            encoding = user_data.get("upload_encoding") or KB_UPLOAD_ENCODING
            filename = pending["filename"]
            file_bytes = pending["file_bytes"]

            # Загружаем в backend с выбранными параметрами
            await update.message.reply_text("⏳ Загружаю документ в базу знаний...")
            result = backend_client.upload_document(
                user_id,
                file_bytes,
                filename,
                title=filename,
                encoding=encoding,
                delimiter=delimiter,
            )

            # Очищаем состояние мастера
            user_data.pop("upload_step", None)
            user_data.pop("pending_upload", None)
            user_data.pop("upload_encoding", None)
            user_data.pop("upload_delimiter", None)

            if result:
                doc_title = result.get("title", filename)
                doc_id = result.get("id", "?")
                success_message = (
                    f"✅ Документ успешно добавлен в базу знаний!\n\n"
                    f"📄 Название: {doc_title}\n"
                    f"🆔 ID: {doc_id}\n"
                    f"✂ Кодировка: {encoding}\n"
                    f"🔹 Делитель: {delimiter or 'нет'}"
                )
                await update.message.reply_text(success_message)
                # Возвращаем пользователя в главное меню
                await start_command(update, context)
            else:
                await update.message.reply_text(
                    "❌ Не удалось загрузить документ. Попробуй ещё раз или обратись к администратору."
                )
            return

    # Кнопка: главное меню
    if message_text.strip() == "🏠 Главное меню":
        await start_command(update, context)
        return

    # Режим выбора документа для просмотра чанков
    kb_chunks_mode = user_data.get("kb_chunks_mode")
    if kb_chunks_mode == "ask_doc_id":
        text = message_text.strip()
        if text.lower() in {"отмена", "cancel"}:
            user_data.pop("kb_chunks_mode", None)
            await update.message.reply_text("❌ Выбор документа отменён.")
            return
        try:
            document_id = int(text)
        except ValueError:
            await update.message.reply_text("❌ ID документа должен быть числом. Попробуй ещё раз или отправь 'отмена'.")
            return

        user_data["kb_chunks_mode"] = None
        user_data["chunks_doc_id"] = document_id
        user_data["chunks_page"] = 0
        user_data["chunks_size"] = 10

        result = backend_client.get_document_chunks(document_id=document_id, page=0, size=10)
        await send_chunks_page(update, context, result)
        return

    # Обработка нажатий на кнопки (основное меню)
    text = message_text.strip()

    # Кнопка: выбрать документ из списка (формат \"Док <id>\")
    if text.startswith("Док "):
        if not is_kb_admin(update):
            await update.message.reply_text("❌ У вас нет прав для управления базой знаний.")
            return
        try:
            doc_id_str = text[4:].strip()
            document_id = int(doc_id_str)
        except ValueError:
            await update.message.reply_text("❌ Не удалось определить ID документа из кнопки. Попробуй ещё раз.")
            return

        user_data["chunks_doc_id"] = document_id
        user_data["chunks_page"] = 0
        user_data["chunks_size"] = 10

        result = backend_client.get_document_chunks(document_id=document_id, page=0, size=10)
        await send_chunks_page(update, context, result)
        return

    # Кнопка: помощь
    if text == "ℹ️ Помощь":
        await help_command(update, context)
        return

    # Кнопка: справка по БЗ
    if text == "🛠 БЗ команды":
        await kb_help_command(update, context)
        return

    # Кнопка: документы БЗ (для админов)
    if text == "📂 Документы БЗ":
        if not is_kb_admin(update):
            await update.message.reply_text("❌ У вас нет прав для управления базой знаний.")
            return
        # Сбрасываем страницу и фильтры, показываем первую страницу
        context.user_data["docs_page"] = 0
        context.user_data["docs_size"] = 10
        context.user_data["docs_language"] = None
        context.user_data["docs_type"] = None
        context.user_data["docs_version"] = None
        result = backend_client.list_documents(page=0, size=10)
        if not result:
            await update.message.reply_text("❌ Не удалось получить список документов.")
            return
        await send_docs_page(update, context, result)
        return

    # Пагинация документов
    if text == "◀ Документы" or text == "Документы ◀":
        if not is_kb_admin(update):
            await update.message.reply_text("❌ У вас нет прав для управления базой знаний.")
            return
        page = max(0, context.user_data.get("docs_page", 0) - 1)
        size = context.user_data.get("docs_size", 10)
        lang = context.user_data.get("docs_language")
        doc_type = context.user_data.get("docs_type")
        version = context.user_data.get("docs_version")
        result = backend_client.list_documents(page=page, size=size, language=lang, document_type=doc_type, version=version)
        if not result:
            await update.message.reply_text("❌ Не удалось получить список документов.")
            return
        await send_docs_page(update, context, result)
        return

    if text == "Документы ▶" or text == "Документы ►":
        if not is_kb_admin(update):
            await update.message.reply_text("❌ У вас нет прав для управления базой знаний.")
            return
        current_page = context.user_data.get("docs_page", 0)
        size = context.user_data.get("docs_size", 10)
        lang = context.user_data.get("docs_language")
        doc_type = context.user_data.get("docs_type")
        version = context.user_data.get("docs_version")
        next_page = current_page + 1
        result = backend_client.list_documents(page=next_page, size=size, language=lang, document_type=doc_type, version=version)
        if not result:
            await update.message.reply_text("❌ Не удалось получить список документов.")
            return
        await send_docs_page(update, context, result)
        return

    # Пагинация чанков
    if text == "◀ Чанки" or text == "Чанки ◀":
        if not is_kb_admin(update):
            await update.message.reply_text("❌ У вас нет прав для управления базой знаний.")
            return
        doc_id = context.user_data.get("chunks_doc_id")
        if not doc_id:
            await update.message.reply_text("❌ Сначала выбери документ (кнопка «📄 Чанки документа»).")
            return
        page = max(0, context.user_data.get("chunks_page", 0) - 1)
        size = context.user_data.get("chunks_size", 10)
        result = backend_client.get_document_chunks(document_id=doc_id, page=page, size=size)
        await send_chunks_page(update, context, result)
        return

    if text == "Чанки ▶" or text == "Чанки ►":
        if not is_kb_admin(update):
            await update.message.reply_text("❌ У вас нет прав для управления базой знаний.")
            return
        doc_id = context.user_data.get("chunks_doc_id")
        if not doc_id:
            await update.message.reply_text("❌ Сначала выбери документ (кнопка «📄 Чанки документа»).")
            return
        current_page = context.user_data.get("chunks_page", 0)
        size = context.user_data.get("chunks_size", 10)
        next_page = current_page + 1
        result = backend_client.get_document_chunks(document_id=doc_id, page=next_page, size=size)
        await send_chunks_page(update, context, result)
        return

    # Кнопка: чанки документа (для админов) — показываем подсказку
    if text == "📄 Чанки документа":
        if not is_kb_admin(update):
            await update.message.reply_text("❌ У вас нет прав для управления базой знаний.")
            return
        context.user_data["kb_chunks_mode"] = "ask_doc_id"
        await update.message.reply_text(
            "🔍 Введи ID документа, чанки которого хочешь посмотреть.\n"
            "Отправь 'отмена' для отмены.",
            reply_markup=ReplyKeyboardMarkup(
                [[KeyboardButton("отмена")]], resize_keyboard=True
            ),
        )
        return

    # Кнопка: загрузка документа — даём подсказку
    if text == "📄 Загрузить документ":
        await update.message.reply_text(
            "📄 Отправь мне текстовый файл (.txt, .md), и я добавлю его в базу знаний."
        )
        return

    # Кнопка: задать вопрос — просто просим ввести текст
    if text == "💬 Задать вопрос":
        await update.message.reply_text("💬 Напиши свой вопрос, и я постараюсь помочь.")
        return

    # Обычное текстовое сообщение — идёт в чат с backend
    # Показываем индикатор "печатает..."
    await context.bot.send_chat_action(chat_id=update.message.chat_id, action="typing")

    # Отправляем запрос в backend
    answer = backend_client.send_message(user_id, message_text)

    if answer:
        await update.message.reply_text(answer)
    else:
        error_message = (
            "😔 Извините, произошла ошибка при обработке вашего запроса.\n"
            "Попробуйте позже или обратитесь к администратору."
        )
        await update.message.reply_text(error_message)


async def handle_document(update: Update, context: ContextTypes.DEFAULT_TYPE):
    """Обработчик загрузки документов."""
    if not is_kb_admin(update):
        await update.message.reply_text("❌ Только администраторы базы знаний могут загружать документы.")
        return

    document = update.message.document
    user_id = str(update.message.chat.id)

    # Проверяем тип файла (принимаем только текстовые)
    allowed_extensions = ['.txt', '.md', '.text']
    filename = document.file_name or "document.txt"

    file_ext = os.path.splitext(filename)[1].lower()
    if file_ext not in allowed_extensions:
        await update.message.reply_text(
            f"❌ Поддерживаются только текстовые файлы (.txt, .md). "
            f"Получен файл с расширением: {file_ext}"
        )
        return

    # Проверяем размер файла (Telegram ограничивает до 20MB, но мы ограничим до 10MB)
    if document.file_size and document.file_size > 10 * 1024 * 1024:
        await update.message.reply_text(
            "❌ Файл слишком большой. Максимальный размер: 10MB"
        )
        return

    logger.info(f"Получен документ от пользователя {user_id}: {filename}")

    # Показываем индикатор "загружает файл..."
    await context.bot.send_chat_action(chat_id=update.message.chat_id, action="upload_document")

    try:
        # Скачиваем файл через Telegram API
        file = await context.bot.get_file(document.file_id)
        file_content = await file.download_as_bytearray()

        # Сохраняем файл во временном состоянии и запускаем мастер выбора кодировки/делителя
        context.user_data["pending_upload"] = {
            "file_bytes": bytes(file_content),
            "filename": filename,
        }
        context.user_data["upload_step"] = "ask_encoding"
        await update.message.reply_text(
            "📄 Файл получен. Теперь выбери кодировку файла или введи её вручную:\n"
            "- UTF-8\n"
            "- Windows-1251\n"
            "Или напиши своё значение. Для отмены отправь 'отмена'.",
            reply_markup=ReplyKeyboardMarkup(
                [
                    [KeyboardButton("UTF-8"), KeyboardButton("Windows-1251")],
                    [KeyboardButton("отмена")],
                ],
                resize_keyboard=True,
            ),
        )

    except Exception as e:
        logger.error(f"Ошибка при обработке документа: {e}", exc_info=True)
        await update.message.reply_text(
            "❌ Произошла ошибка при обработке файла. Попробуй позже."
        )


def parse_kb_filters(args: List[str]) -> (int, int, Optional[str], Optional[str], Optional[str]):
    """Парсим аргументы для /kb_docs: page size language type version в формате key=value или позиционно."""
    page = 0
    size = 20
    language = None
    doc_type = None
    version = None

    for arg in args:
        if "=" in arg:
            key, value = arg.split("=", 1)
            key = key.lower()
            value = value.strip()
            if key == "page" and value.isdigit():
                page = int(value)
            elif key == "size" and value.isdigit():
                size = int(value)
            elif key in ("lang", "language"):
                language = value
            elif key in ("type", "doc_type", "doctype"):
                doc_type = value
            elif key in ("ver", "version"):
                version = value
        else:
            # Позиционные аргументы: page size
            if arg.isdigit():
                if page == 0:
                    page = int(arg)
                elif size == 20:
                    size = int(arg)

    return page, size, language, doc_type, version


async def kb_docs_command(update: Update, context: ContextTypes.DEFAULT_TYPE):
    """Список документов базы знаний (только для админов)."""
    if not is_kb_admin(update):
        await update.message.reply_text("❌ У вас нет прав для управления базой знаний.")
        return

    page, size, language, doc_type, version = parse_kb_filters(context.args or [])
    result = backend_client.list_documents(page=page, size=size, language=language, document_type=doc_type, version=version)

    if not result:
        await update.message.reply_text("❌ Не удалось получить список документов.")
        return

    content = result.get("content") or result.get("content", result.get("content"))
    # В случае Page<T> Spring отдает поля: content, totalElements, totalPages, number, size
    # Сохраняем фильтры и текущую страницу в user_data
    user_data = context.user_data
    user_data["docs_page"] = page
    user_data["docs_size"] = size
    user_data["docs_language"] = language
    user_data["docs_type"] = doc_type
    user_data["docs_version"] = version

    await send_docs_page(update, context, result)


async def kb_chunks_command(update: Update, context: ContextTypes.DEFAULT_TYPE):
    """Список чанков документа (только для админов)."""
    if not is_kb_admin(update):
        await update.message.reply_text("❌ У вас нет прав для управления базой знаний.")
        return

    if not context.args:
        await update.message.reply_text("Использование: /kb_chunks <document_id> [page] [size]")
        return

    try:
        document_id = int(context.args[0])
    except ValueError:
        await update.message.reply_text("❌ document_id должен быть числом.")
        return

    page = int(context.args[1]) if len(context.args) > 1 and context.args[1].isdigit() else 0
    size = int(context.args[2]) if len(context.args) > 2 and context.args[2].isdigit() else 10

    result = backend_client.get_document_chunks(document_id=document_id, page=page, size=size)
    context.user_data["chunks_doc_id"] = document_id
    context.user_data["chunks_page"] = page
    context.user_data["chunks_size"] = size

    await send_chunks_page(update, context, result)


async def kb_delete_doc_command(update: Update, context: ContextTypes.DEFAULT_TYPE):
    """Удалить документ (только для админов)."""
    if not is_kb_admin(update):
        await update.message.reply_text("❌ У вас нет прав для управления базой знаний.")
        return

    if not context.args:
        await update.message.reply_text("Использование: /kb_del_doc <document_id>")
        return

    try:
        document_id = int(context.args[0])
    except ValueError:
        await update.message.reply_text("❌ document_id должен быть числом.")
        return

    if backend_client.delete_document(document_id):
        await update.message.reply_text(f"✅ Документ {document_id} и его чанки удалены.")
    else:
        await update.message.reply_text(f"❌ Не удалось удалить документ {document_id}.")


async def kb_delete_chunk_command(update: Update, context: ContextTypes.DEFAULT_TYPE):
    """Удалить чанк (только для админов)."""
    if not is_kb_admin(update):
        await update.message.reply_text("❌ У вас нет прав для управления базой знаний.")
        return

    if not context.args:
        await update.message.reply_text("Использование: /kb_del_chunk <chunk_id>")
        return

    try:
        chunk_id = int(context.args[0])
    except ValueError:
        await update.message.reply_text("❌ chunk_id должен быть числом.")
        return

    if backend_client.delete_chunk(chunk_id):
        await update.message.reply_text(f"✅ Чанк {chunk_id} удалён.")
    else:
        await update.message.reply_text(f"❌ Не удалось удалить чанк {chunk_id}.")


async def kb_edit_chunk_command(update: Update, context: ContextTypes.DEFAULT_TYPE):
    """Отредактировать чанк (только для админов).

    Использование: /kb_edit_chunk <chunk_id> <новый текст>
    """
    if not is_kb_admin(update):
        await update.message.reply_text("❌ У вас нет прав для управления базой знаний.")
        return

    if len(context.args) < 2:
        await update.message.reply_text("Использование: /kb_edit_chunk <chunk_id> <новый текст>")
        return

    try:
        chunk_id = int(context.args[0])
    except ValueError:
        await update.message.reply_text("❌ chunk_id должен быть числом.")
        return

    new_content = " ".join(context.args[1:]).strip()
    if not new_content:
        await update.message.reply_text("❌ Новый текст чанка не может быть пустым.")
        return

    result = backend_client.update_chunk(chunk_id, new_content)
    if result:
        await update.message.reply_text(f"✅ Чанк {chunk_id} успешно обновлён.")
    else:
        await update.message.reply_text(f"❌ Не удалось обновить чанк {chunk_id}.")


def main():
    """Главная функция для запуска бота."""
    logger.info("Запуск Telegram бота...")
    logger.info(f"Backend URL: {BACKEND_URL}")

    # Создаём приложение
    try:
        application = Application.builder().token(TELEGRAM_BOT_TOKEN).build()
    except Exception as e:
        logger.error(f"Ошибка при создании приложения: {e}")
        logger.error("Проверь версию python-telegram-bot: pip install --upgrade python-telegram-bot")
        raise

    # Регистрируем обработчики
    application.add_handler(CommandHandler("start", start_command))
    application.add_handler(CommandHandler("help", help_command))

    # Команды для управления базой знаний (только для админов)
    application.add_handler(CommandHandler("kb_help", kb_help_command))
    application.add_handler(CommandHandler("kb_docs", kb_docs_command))
    application.add_handler(CommandHandler("kb_chunks", kb_chunks_command))
    application.add_handler(CommandHandler("kb_del_doc", kb_delete_doc_command))
    application.add_handler(CommandHandler("kb_del_chunk", kb_delete_chunk_command))
    application.add_handler(CommandHandler("kb_edit_chunk", kb_edit_chunk_command))

    # Общие обработчики
    application.add_handler(MessageHandler(filters.TEXT & ~filters.COMMAND, handle_text_message))
    application.add_handler(MessageHandler(filters.Document.ALL, handle_document))

    # Запускаем бота
    logger.info("Бот запущен и готов к работе!")
    try:
        application.run_polling(
            allowed_updates=Update.ALL_TYPES,
            drop_pending_updates=True
        )
    except KeyboardInterrupt:
        logger.info("Остановка бота...")
    except Exception as e:
        logger.error(f"Критическая ошибка: {e}", exc_info=True)
        raise


if __name__ == "__main__":
    main()

