-- Добавляем поля язык, версия и тип документа
ALTER TABLE knowledge_document
    ADD COLUMN IF NOT EXISTS language VARCHAR(10) NOT NULL DEFAULT 'ru',
    ADD COLUMN IF NOT EXISTS version VARCHAR(50),
    ADD COLUMN IF NOT EXISTS document_type VARCHAR(20) DEFAULT 'OTHER';

-- Создаём индекс для фильтрации по типу документа (для быстрого поиска)
CREATE INDEX IF NOT EXISTS idx_knowledge_document_type ON knowledge_document(document_type);
CREATE INDEX IF NOT EXISTS idx_knowledge_document_language ON knowledge_document(language);

