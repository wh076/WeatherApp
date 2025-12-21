-- Таблица городов
CREATE TABLE IF NOT EXISTS cities (
    id INTEGER PRIMARY KEY AUTO_INCREMENT,
    name VARCHAR(100) NOT NULL,
    country VARCHAR(100),
    country_code VARCHAR(10),
    latitude DECIMAL(9,6),
    longitude DECIMAL(9,6),
    last_searched TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- Таблица настроек приложения
CREATE TABLE IF NOT EXISTS app_settings (
    setting_key VARCHAR(50) PRIMARY KEY,
    setting_value VARCHAR(255),
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- Таблица истории поиска
CREATE TABLE IF NOT EXISTS search_history (
    id INTEGER PRIMARY KEY AUTO_INCREMENT,
    city_name VARCHAR(100),
    searched_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- Вставляем настройки по умолчанию
INSERT OR IGNORE INTO app_settings (setting_key, setting_value) VALUES
    ('default_city', 'Moscow'),
    ('temperature_unit', 'celsius'),
    ('language', 'ru');

-- Создаем индексы для производительности
CREATE INDEX IF NOT EXISTS idx_cities_name ON cities(name);
CREATE INDEX IF NOT EXISTS idx_search_history_date ON search_history(searched_at DESC);