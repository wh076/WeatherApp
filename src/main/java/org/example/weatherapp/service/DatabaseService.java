package org.example.weatherapp.service;

import org.example.weatherapp.model.City;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * Сервис для работы с базой данных H2
 */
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

    /**
     * Инициализация базы данных
     */
    private void initDatabase() {
        try {
            logger.info("Подключение к базе данных H2...");
            connection = DriverManager.getConnection(DB_URL, DB_USER, DB_PASSWORD);

            // Создаем таблицы
            createTables();

            logger.info("База данных успешно инициализирована: {}", DB_URL);

        } catch (SQLException e) {
            logger.error("Ошибка инициализации базы данных", e);
            throw new RuntimeException("Не удалось инициализировать базу данных", e);
        }
    }

    /**
     * Создание таблиц
     */
    private void createTables() {
        String[] sqlStatements = {
                // Таблица городов
                "CREATE TABLE IF NOT EXISTS cities (" +
                        "    id INT AUTO_INCREMENT PRIMARY KEY," +
                        "    name VARCHAR(100) NOT NULL," +
                        "    country VARCHAR(100)," +
                        "    country_code VARCHAR(10)," +
                        "    latitude DECIMAL(9,6)," +
                        "    longitude DECIMAL(9,6)," +
                        "    last_searched TIMESTAMP DEFAULT CURRENT_TIMESTAMP" +
                        ")",

                // Таблица настроек
                "CREATE TABLE IF NOT EXISTS app_settings (" +
                        "    setting_key VARCHAR(50) PRIMARY KEY," +
                        "    setting_value VARCHAR(255)," +
                        "    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP" +
                        ")",

                // Таблица истории поиска
                "CREATE TABLE IF NOT EXISTS search_history (" +
                        "    id INT AUTO_INCREMENT PRIMARY KEY," +
                        "    city_name VARCHAR(100)," +
                        "    searched_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP" +
                        ")"
        };

        try (Statement stmt = connection.createStatement()) {
            for (String sql : sqlStatements) {
                stmt.execute(sql);
            }
            logger.info("Таблицы базы данных созданы");

            // Добавляем настройки по умолчанию
            initDefaultSettings();

        } catch (SQLException e) {
            logger.error("Ошибка создания таблиц", e);
        }
    }

    /**
     * Инициализация настроек по умолчанию
     */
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

    /**
     * Сохранить город в базу данных
     */
    public void saveCity(City city) {
        logger.info("Сохранение города: {}", city.getName());

        String sql = "INSERT INTO cities (name, country, country_code, latitude, longitude) " +
                "VALUES (?, ?, ?, ?, ?)";

        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setString(1, city.getName());
            pstmt.setString(2, city.getCountry());
            pstmt.setString(3, city.getCountryCode());
            pstmt.setDouble(4, city.getLatitude());
            pstmt.setDouble(5, city.getLongitude());

            pstmt.executeUpdate();
            logger.info("Город сохранен в БД: {}", city.getName());

        } catch (SQLException e) {
            logger.error("Ошибка сохранения города: {}", city.getName(), e);
        }
    }

    /**
     * Получить последний сохраненный город
     */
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

        logger.info("Сохраненных городов не найдено");
        return null;
    }

    /**
     * Получить настройку
     */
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

    /**
     * Сохранить настройку
     */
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

    /**
     * Сохранить историю поиска
     */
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

    /**
     * Закрыть соединение с БД
     */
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
}