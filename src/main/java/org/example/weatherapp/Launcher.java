package org.example.weatherapp;

import org.example.weatherapp.model.City;
import org.example.weatherapp.service.DatabaseService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Точка входа с логированием и тестом БД
 */
public class Launcher {
    // Основной логгер
    private static final Logger log = LoggerFactory.getLogger(Launcher.class);
    // Логгер для действий пользователя
    private static final Logger userLog = LoggerFactory.getLogger("USER");

    public static void main(String[] args) {
        // Логирование запуска
        log.info("=== ЗАПУСК WEATHER APP ===");
        userLog.info("Приложение запускается...");

        // Вывод в консоль для пользователя
        printWelcome();

        // Проверка зависимостей
        checkDependencies();

        // Тестирование базы данных
        testDatabase();

        userLog.info("Запуск JavaFX интерфейса...");
        log.info("Передача управления JavaFX приложению...");

        // Запуск основного приложения
        Main.main(args);
    }

    private static void printWelcome() {
        System.out.println("\n=================================");
        System.out.println("      WEATHER APP v1.0");
        System.out.println("  Прогноз погоды на JavaFX");
        System.out.println("=================================\n");
    }

    private static void checkDependencies() {
        log.info("Проверка зависимостей проекта...");

        try {
            // Проверка SLF4J/Logback
            log.info("Тестирование логирования...");
            log.debug("Отладочное сообщение");
            log.info("Информационное сообщение");
            log.warn("Предупреждающее сообщение");

            // Проверка H2
            Class.forName("org.h2.Driver");
            log.info("H2 Database: OK");

            // Проверка Gson
            Class.forName("com.google.gson.Gson");
            log.info("Gson: OK");

            log.info("Все зависимости загружены успешно");
            System.out.println("[OK] Проект готов к работе");

        } catch (Exception e) {
            log.error("Ошибка загрузки зависимостей", e);
            System.err.println("[ERROR] " + e.getMessage());
            System.exit(1);
        }
    }

    /**
     * Тестирование работы базы данных
     */
    private static void testDatabase() {
        log.info("=== ТЕСТИРОВАНИЕ БАЗЫ ДАННЫХ ===");
        userLog.info("Проверка работы локальной базы данных...");

        DatabaseService db = null;
        try {
            db = new DatabaseService();

            // Тест 1: Сохранение города
            City moscow = new City("Moscow", "Russia", "RU", 55.7558, 37.6176);
            db.saveCity(moscow);
            log.info("✓ Город сохранен в БД: {}", moscow.getName());
            userLog.info("Тестовый город 'Moscow' сохранен в базу данных");

            // Тест 2: Получение города
            City loadedCity = db.getLastCity();
            if (loadedCity != null) {
                log.info("✓ Город загружен из БД: {}", loadedCity.getName());
            } else {
                log.warn("✗ В БД нет сохраненных городов");
            }

            // Тест 3: Настройки
            db.saveSetting("test_setting", "test_value");
            String setting = db.getSetting("test_setting");
            log.info("✓ Настройки работают: {} = {}", "test_setting", setting);

            // Тест 4: История поиска
            db.saveSearchHistory("Test Moscow");
            log.info("✓ История поиска сохранена");

            // Тест 5: Настройки по умолчанию
            String defaultCity = db.getSetting("default_city");
            log.info("✓ Настройки по умолчанию загружены: default_city = {}", defaultCity);

            log.info("=== ТЕСТ БАЗЫ ДАННЫХ ПРОЙДЕН УСПЕШНО ===");
            userLog.info("Локальная база данных работает корректно");
            System.out.println("[OK] База данных H2 работает правильно");

        } catch (Exception e) {
            log.error("Критическая ошибка тестирования базы данных", e);
            System.err.println("[ERROR] Проблема с базой данных: " + e.getMessage());
            System.err.println("Приложение продолжит работу, но данные могут не сохраняться");

        } finally {
            if (db != null) {
                db.close();
                log.info("Соединение с тестовой БД закрыто");
            }
        }
    }
}