package org.example.weatherapp.util;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Утилита для логирования (совместимая с Java 8)
 */
public class LoggerUtil {

    /**
     * Получить логгер для класса
     */
    public static Logger getLogger(Class<?> clazz) {
        return LoggerFactory.getLogger(clazz);
    }

    /**
     * Получить пользовательский логгер
     */
    public static Logger getUserLogger() {
        return LoggerFactory.getLogger("USER");
    }

    /**
     * Простой тест логирования
     */
    public static void testLogging() {
        Logger log = LoggerFactory.getLogger(LoggerUtil.class);
        log.info("Логирование работает корректно");

        Logger userLog = LoggerFactory.getLogger("USER");
        userLog.info("Пользовательское логирование работает");
    }
}