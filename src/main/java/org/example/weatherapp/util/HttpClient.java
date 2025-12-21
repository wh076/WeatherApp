package org.example.weatherapp.util;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;

/**
 * Простой HTTP клиент для работы с OpenWeatherMap API
 */
public class HttpClient {
    private static final Logger logger = LoggerFactory.getLogger(HttpClient.class);

    /**
     * Выполнить GET запрос к API
     */
    public static String get(String urlString) throws IOException {
        logger.debug("Выполнение GET запроса: {}", urlString);

        URL url = new URL(urlString);
        HttpURLConnection connection = (HttpURLConnection) url.openConnection();
        connection.setRequestMethod("GET");
        connection.setConnectTimeout(5000);
        connection.setReadTimeout(10000);

        int responseCode = connection.getResponseCode();
        logger.debug("HTTP Response Code: {}", responseCode);

        if (responseCode == HttpURLConnection.HTTP_OK) {
            BufferedReader in = null;
            try {
                in = new BufferedReader(new InputStreamReader(connection.getInputStream()));
                String inputLine;
                StringBuilder response = new StringBuilder();

                while ((inputLine = in.readLine()) != null) {
                    response.append(inputLine);
                }

                logger.debug("Получен ответ длиной {} символов", response.length());
                return response.toString();
            } finally {
                if (in != null) {
                    try {
                        in.close();
                    } catch (IOException e) {
                        logger.error("Ошибка закрытия потока", e);
                    }
                }
            }

        } else if (responseCode == 401) {
            logger.error("Ошибка авторизации API. Проверьте API ключ");
            throw new IOException("Неверный API ключ (HTTP 401)");
        } else if (responseCode == 404) {
            logger.warn("Ресурс не найден: {}", urlString);
            throw new IOException("Ресурс не найден (HTTP 404)");
        } else if (responseCode == 429) {
            logger.error("Превышен лимит запросов к API");
            throw new IOException("Превышен лимит запросов (HTTP 429)");
        } else {
            logger.error("HTTP ошибка: {} для URL: {}", responseCode, urlString);
            throw new IOException("HTTP ошибка: " + responseCode);
        }
    }

    /**
     * Проверить доступность API
     */
    public static boolean testApiConnection() {
        logger.info("Тестирование соединения с OpenWeatherMap API...");

        try {
            // Проверяем API ключ
            if (!ApiConfig.isApiKeyValid()) {
                logger.error("API ключ не валиден");
                return false;
            }

            // Простая проверка доступности API через геокодирование Москвы
            String testUrl = ApiConfig.getGeocodingUrl("Moscow", 1);
            logger.debug("Тестовый URL: {}", testUrl);

            get(testUrl);
            logger.info("Соединение с OpenWeatherMap API успешно установлено");
            return true;

        } catch (Exception e) {
            logger.error("Ошибка соединения с API: {}", e.getMessage());
            return false;
        }
    }
}