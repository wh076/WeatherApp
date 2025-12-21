package org.example.weatherapp.service;

import org.example.weatherapp.model.City;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.*;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;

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
        initDatabase();
    }

    /**
     * Инициализация базы данных
     */
    private void initDatabase() {
        try {
            logger.info("Инициализация базы данных...");

            // Загружаем драйвер H2
            Class.forName("org.h2.Driver");

            // Подключаемся к БД
            connection = DriverManager.getConnection(DB_URL, DB_USER, DB_PASSWORD);
            logger.info("Подключение к H2 базе данных установлено: {}", DB_URL);

            // Создаем таблицы
            executeSqlScript("/db/init.sql");

            logger.info("База данных успешно инициализирована");

        } catch (Exception e) {
            logger.error("Критическая ошибка инициализации базы данных", e);
            throw new RuntimeException("Не удалось инициализировать базу данных", e);
        }
    }

    /**
     * Выполнение SQL скрипта
     */
    private void executeSqlScript(String scriptPath) {
        logger.debug("Выполнение SQL скрипта: {}", scriptPath);

        try (InputStream inputStream = getClass().getResourceAsStream(scriptPath);
             BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream))) {

            if (inputStream == null) {
                logger.error("Файл SQL скрипта не найден: {}", scriptPath);
                return;
            }

            StringBuilder sql = new StringBuilder();
            String line;

            while ((line = reader.readLine()) != null) {
                sql.append(line).append("\n");
            }

            try (Statement stmt = connection.createStatement()) {
                stmt.execute(sql.toString());
                logger.info("SQL скрипт успешно выполнен: {}", scriptPath);
            }

        } catch (Exception e) {
            logger.error("Ошибка выполнения SQL скрипта {}", scriptPath, e);
        }
    }

    /**
     * Сохранить город
     */
    public void saveCity(City city) {
        logger.debug("Сохранение города в БД: {}", city.getName());

        String sql = "INSERT INTO cities (name, country, country_code, latitude, longitude, last_searched) " +
                "VALUES (?, ?, ?, ?, ?, CURRENT_TIMESTAMP)";

        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setString(1, city.getName());
            pstmt.setString(2, city.getCountry());
            pstmt.setString(3, city.getCountryCode());
            pstmt.setDouble(4, city.getLatitude());
            pstmt.setDouble(5, city.getLongitude());

            int rows = pstmt.executeUpdate();
            logger.info("Город сохранен в БД: {} (затронуто строк: {})", city.getName(), rows);

        } catch (SQLException e) {
            logger.error("Ошибка сохранения города: {}", city.getName(), e);
        }
    }

    /**
     * Получить последний сохраненный город
     */
    public City getLastCity() {
        logger.debug("Загрузка последнего города из БД");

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

                logger.info("Загружен последний город из БД: {}", city.getName());
                return city;
            } else {
                logger.info("В БД нет сохраненных городов");
            }

        } catch (SQLException e) {
            logger.error("Ошибка загрузки города из БД", e);
        }

        return null;
    }

    /**
     * Сохранить историю поиска
     */
    public void saveSearchHistory(String cityName) {
        logger.debug("Сохранение в историю поиска: {}", cityName);

        String sql = "INSERT INTO search_history (city_name) VALUES (?)";

        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setString(1, cityName);
            pstmt.executeUpdate();
            logger.debug("История поиска сохранена: {}", cityName);

        } catch (SQLException e) {
            logger.error("Ошибка сохранения истории поиска: {}", cityName, e);
        }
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
                    String value = rs.getString("setting_value");
                    logger.debug("Настройка получена: {} = {}", key, value);
                    return value;
                }
            }

        } catch (SQLException e) {
            logger.error("Ошибка получения настройки: {}", key, e);
        }

        logger.debug("Настройка не найдена: {}", key);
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
            logger.info("Настройка сохранена в БД: {} = {}", key, value);

        } catch (SQLException e) {
            logger.error("Ошибка сохранения настройки: {}", key, e);
        }
    }

    /**
     * Закрытие соединения
     */
    public void close() {
        try {
            if (connection != null && !connection.isClosed()) {
                connection.close();
                logger.info("Соединение с базой данных закрыто");
            }
        } catch (SQLException e) {
            logger.error("Ошибка закрытия соединения с БД", e);
        }
    }
}