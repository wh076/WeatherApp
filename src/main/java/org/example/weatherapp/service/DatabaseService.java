package org.example.weatherapp.service;

import org.example.weatherapp.model.City;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.*;

public class DatabaseService {
    private static final Logger logger = LoggerFactory.getLogger(DatabaseService.class);
    private static final String DB_URL = "jdbc:h2:./data/weather_db";
    private static final String DB_USER = "sa";
    private static final String DB_PASSWORD = "";
    private Connection connection;

    public DatabaseService() {
        logger.info("Инициализация DatabaseService...");
        initDatabase();
    }

    private void initDatabase() {
        try {
            logger.info("Подключение к базе данных H2...");
            connection = DriverManager.getConnection(DB_URL, DB_USER, DB_PASSWORD);
            createTables();
            logger.info("База данных успешно инициализирована: {}", DB_URL);
        } catch (SQLException e) {
            logger.error("Ошибка инициализации базы данных", e);
            throw new RuntimeException("Не удалось инициализировать базу данных", e);
        }
    }

    private void createTables() {
        String[] sqlStatements = {
                "CREATE TABLE IF NOT EXISTS cities (" +
                        "id INT AUTO_INCREMENT PRIMARY KEY," +
                        "name VARCHAR(100) NOT NULL," +
                        "country VARCHAR(100)," +
                        "country_code VARCHAR(10)," +
                        "latitude DECIMAL(9,6)," +
                        "longitude DECIMAL(9,6)," +
                        "last_searched TIMESTAMP DEFAULT CURRENT_TIMESTAMP" +
                        ")",
                "CREATE TABLE IF NOT EXISTS app_settings (" +
                        "setting_key VARCHAR(50) PRIMARY KEY," +
                        "setting_value VARCHAR(255)," +
                        "updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP" +
                        ")",
                "CREATE TABLE IF NOT EXISTS search_history (" +
                        "id INT AUTO_INCREMENT PRIMARY KEY," +
                        "city_name VARCHAR(100)," +
                        "searched_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP" +
                        ")",
                "CREATE TABLE IF NOT EXISTS weather_cache (" +
                        "cache_id INT AUTO_INCREMENT PRIMARY KEY," +
                        "city_id INT NOT NULL," +
                        "weather_data CLOB NOT NULL," +
                        "cached_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP," +
                        "expires_at TIMESTAMP NOT NULL," +
                        "FOREIGN KEY (city_id) REFERENCES cities(id) ON DELETE CASCADE" +
                        ")",
                "CREATE TABLE IF NOT EXISTS forecast_cache (" +
                        "    cache_id INT AUTO_INCREMENT PRIMARY KEY," +
                        "    city_id INT NOT NULL," +
                        "    forecast_data CLOB NOT NULL," +
                        "    cached_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP," +
                        "    expires_at TIMESTAMP NOT NULL," +
                        "    FOREIGN KEY (city_id) REFERENCES cities(id) ON DELETE CASCADE" +
                        ")"
        };
        try (Statement stmt = connection.createStatement()) {
            for (String sql : sqlStatements) {
                stmt.execute(sql);
            }
            logger.info("Таблицы базы данных созданы");
            initDefaultSettings();
        } catch (SQLException e) {
            logger.error("Ошибка создания таблиц", e);
        }
    }

    private void initDefaultSettings() {
        String[][] defaultSettings = {
                {"default_city", "Moscow"},
                {"temperature_unit", "celsius"},
                {"language", "ru"}
        };
        String sql = "MERGE INTO app_settings (setting_key, setting_value) VALUES (?, ?)";
        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            for (String[] setting : defaultSettings) {
                pstmt.setString(1, setting[0]);
                pstmt.setString(2, setting[1]);
                pstmt.executeUpdate();
            }
            logger.info("Настройки по умолчанию добавлены");
        } catch (SQLException e) {
            logger.error("Ошибка добавления настроек", e);
        }
    }

    public void saveCity(City city) {
        logger.info("Сохранение города: {}", city.getName());
        String sql = "INSERT INTO cities (name, country, country_code, latitude, longitude) " +
                "VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement pstmt = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            pstmt.setString(1, city.getName());
            pstmt.setString(2, city.getCountry());
            pstmt.setString(3, city.getCountryCode());
            pstmt.setDouble(4, city.getLatitude());
            pstmt.setDouble(5, city.getLongitude());
            pstmt.executeUpdate();
            try (ResultSet generatedKeys = pstmt.getGeneratedKeys()) {
                if (generatedKeys.next()) {
                    city.setId(generatedKeys.getInt(1));
                }
            }
            logger.info("Город сохранен в БД: {}", city.getName());
        } catch (SQLException e) {
            logger.error("Ошибка сохранения города: {}", city.getName(), e);
        }
    }

    public City getCityByNameAndCountry(String name, String countryCode) {
        String sql = "SELECT * FROM cities WHERE name = ? AND country_code = ?";
        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setString(1, name);
            pstmt.setString(2, countryCode);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    City city = new City();
                    city.setId(rs.getInt("id"));
                    city.setName(rs.getString("name"));
                    city.setCountry(rs.getString("country"));
                    city.setCountryCode(rs.getString("country_code"));
                    city.setLatitude(rs.getDouble("latitude"));
                    city.setLongitude(rs.getDouble("longitude"));
                    return city;
                }
            }
        } catch (SQLException e) {
            logger.error("Ошибка поиска города по имени и стране", e);
        }
        return null;
    }

    public City getLastCity() {
        logger.debug("Поиск последнего города...");
        String sql = "SELECT * FROM cities ORDER BY last_searched DESC LIMIT 1";
        try (Statement stmt = connection.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            if (rs.next()) {
                City city = new City();
                city.setId(rs.getInt("id"));
                city.setName(rs.getString("name"));
                city.setCountry(rs.getString("country"));
                city.setCountryCode(rs.getString("country_code"));
                city.setLatitude(rs.getDouble("latitude"));
                city.setLongitude(rs.getDouble("longitude"));
                logger.info("Найден последний город: {}", city.getName());
                return city;
            }
        } catch (SQLException e) {
            logger.error("Ошибка поиска города", e);
        }
        return null;
    }

    public void saveWeatherCache(int cityId, String weatherJson) {
        logger.info("Сохранение погоды в кэш для города ID: {}", cityId);
        String sql = "INSERT INTO weather_cache (city_id, weather_data, expires_at) " +
                "VALUES (?, ?, DATEADD('MINUTE', ?, CURRENT_TIMESTAMP))";
        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setInt(1, cityId);
            pstmt.setString(2, weatherJson);
            pstmt.setInt(3, 10); // 10 минут — CACHE_DURATION
            pstmt.executeUpdate();
            logger.info("Погода закэширована для города ID: {}", cityId);
        } catch (SQLException e) {
            logger.error("Ошибка сохранения кэша погоды", e);
        }
    }

    public String getWeatherCache(int cityId) {
        logger.debug("Проверка кэша для города ID: {}", cityId);
        String sql = "SELECT weather_data FROM weather_cache " +
                "WHERE city_id = ? AND expires_at > CURRENT_TIMESTAMP " +
                "ORDER BY cached_at DESC LIMIT 1";
        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setInt(1, cityId);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    String data = rs.getString("weather_data");
                    logger.info("Кэш найден для города ID: {}", cityId);
                    return data;
                }
            }
        } catch (SQLException e) {
            logger.error("Ошибка чтения кэша", e);
        }
        logger.debug("Актуальный кэш не найден для города ID: {}", cityId);
        return null;
    }

    public String getSetting(String key) {
        logger.debug("Получение настройки: {}", key);
        String sql = "SELECT setting_value FROM app_settings WHERE setting_key = ?";
        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setString(1, key);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    return rs.getString("setting_value");
                }
            }
        } catch (SQLException e) {
            logger.error("Ошибка получения настройки: {}", key, e);
        }
        return null;
    }

    public void saveSetting(String key, String value) {
        logger.info("Сохранение настройки: {} = {}", key, value);
        String sql = "MERGE INTO app_settings (setting_key, setting_value) VALUES (?, ?)";
        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setString(1, key);
            pstmt.setString(2, value);
            pstmt.executeUpdate();
            logger.info("Настройка сохранена: {} = {}", key, value);
        } catch (SQLException e) {
            logger.error("Ошибка сохранения настройки", e);
        }
    }

    public void saveSearchHistory(String cityName) {
        logger.debug("Сохранение истории поиска: {}", cityName);
        String sql = "INSERT INTO search_history (city_name) VALUES (?)";
        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setString(1, cityName);
            pstmt.executeUpdate();
            logger.debug("История поиска сохранена: {}", cityName);
        } catch (SQLException e) {
            logger.error("Ошибка сохранения истории поиска", e);
        }
    }

    public void close() {
        try {
            if (connection != null && !connection.isClosed()) {
                connection.close();
                logger.info("Соединение с базой данных закрыто");
            }
        } catch (SQLException e) {
            logger.error("Ошибка закрытия соединения", e);
        }
    }
    public void saveForecastCache(int cityId, String forecastJson) {
        logger.info("Сохранение прогноза в кэш для города ID: {}", cityId);
        String sql = "INSERT INTO forecast_cache (city_id, forecast_data, expires_at) " +
                "VALUES (?, ?, DATEADD('MINUTE', ?, CURRENT_TIMESTAMP))";
        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setInt(1, cityId);
            pstmt.setString(2, forecastJson);
            pstmt.setInt(3, 60); // Прогноз кэшируем на 1 час (достаточно)
            pstmt.executeUpdate();
            logger.info("Прогноз закэширован для города ID: {}", cityId);
        } catch (SQLException e) {
            logger.error("Ошибка сохранения кэша прогноза", e);
        }
    }

    // Получить прогноз из кэша
    public String getForecastCache(int cityId) {
        logger.debug("Проверка кэша прогноза для города ID: {}", cityId);
        String sql = "SELECT forecast_data FROM forecast_cache " +
                "WHERE city_id = ? AND expires_at > CURRENT_TIMESTAMP " +
                "ORDER BY cached_at DESC LIMIT 1";
        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setInt(1, cityId);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    String data = rs.getString("forecast_data");
                    logger.info("Кэш прогноза найден для города ID: {}", cityId);
                    return data;
                }
            }
        } catch (SQLException e) {
            logger.error("Ошибка чтения кэша прогноза", e);
        }
        logger.debug("Актуальный кэш прогноза не найден для города ID: {}", cityId);
        return null;
    }
}