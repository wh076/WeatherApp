package org.example.weatherapp;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Точка входа с логированием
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

        userLog.info("Запуск JavaFX интерфейса...");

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
}