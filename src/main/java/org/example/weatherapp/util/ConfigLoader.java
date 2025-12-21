package org.example.weatherapp.util;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

public class ConfigLoader {
    private static final Properties properties = new Properties();

    static {
        try (InputStream input = ConfigLoader.class.getClassLoader().getResourceAsStream("config.properties")) {
            if (input == null) {
                System.err.println("Не найден config.properties");
                throw new RuntimeException("Файл конфигурации отсутствует!");
            }
            properties.load(input);
        } catch (IOException e) {
            System.err.println("Ошибка загрузки config.properties: " + e.getMessage());
            throw new RuntimeException("Не удалось загрузить конфигурацию", e);
        }
    }

    public static String getProperty(String key) {
        return properties.getProperty(key);
    }

    public static String getOpenWeatherApiKey() {
        return getProperty("openweathermap.api.key");
    }
}