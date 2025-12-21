package org.example.weatherapp.util;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;

public class ApiClient {

    public ApiClient() {
        if (!ApiConfig.isApiKeyValid()) {
            System.err.println("API ключ невалиден! Приложение может не работать.");
        }
        System.out.println("ApiClient создан");
    }

    private String executeGetRequest(String urlString) {
        StringBuilder response = new StringBuilder();

        try {
            System.out.println("Запрос URL: " + urlString);

            URL url = new URL(urlString);
            HttpURLConnection connection = (HttpURLConnection) url.openConnection();
            connection.setRequestMethod("GET");
            connection.setRequestProperty("User-Agent", "WeatherApp/1.0");
            connection.setConnectTimeout(10000);
            connection.setReadTimeout(10000);

            int responseCode = connection.getResponseCode();
            System.out.println("Ответ API: статус " + responseCode);

            if (responseCode == 200) {
                try (BufferedReader reader = new BufferedReader(
                        new InputStreamReader(connection.getInputStream(), "UTF-8"))) {
                    String line;
                    while ((line = reader.readLine()) != null) {
                        response.append(line);
                    }
                }
                System.out.println("Ответ получен успешно, длина: " + response.length() + " символов");
                return response.toString();
            } else {
                System.err.println("Ошибка API: " + responseCode + " - " + connection.getResponseMessage());
                return null;
            }

        } catch (Exception e) {
            System.err.println("Ошибка при выполнении запроса: " + e.getMessage());
            e.printStackTrace();
            return null;
        }
    }

    public String getWeatherByCoords(double lat, double lon) {
        try {
            String url = ApiConfig.getCurrentWeatherUrl(lat, lon,
                    ApiConfig.UNITS_METRIC, ApiConfig.LANGUAGE_RU);

            System.out.println("Запрос погоды по координатам: lat=" + lat + ", lon=" + lon);
            return executeGetRequest(url);

        } catch (Exception e) {
            System.err.println("Ошибка при запросе погоды: " + e.getMessage());
            return null;
        }
    }

    /**
     * Поиск городов по названию
     */
    public String searchCities(String query) {
        try {
            if (query == null || query.trim().isEmpty()) {
                System.out.println("Пустой запрос для поиска городов");
                return "[]";
            }

            String encodedQuery = URLEncoder.encode(query, "UTF-8");
            String url = ApiConfig.getGeocodingUrl(encodedQuery, ApiConfig.MAX_AUTOCOMPLETE_RESULTS);

            System.out.println("Поиск городов: " + query);
            String result = executeGetRequest(url);

            if (result == null) {
                return "[]";
            }
            return result;

        } catch (Exception e) {
            System.err.println("Ошибка при поиске городов: " + e.getMessage());
            return "[]";
        }
    }

    /**
     * Получить прогноз погоды - ИСПРАВЛЕННАЯ ВЕРСИЯ
     */
    public String getForecast(double lat, double lon) {
        try {
            // Используем правильный URL для 5-дневного прогноза
            String encodedLang = URLEncoder.encode(ApiConfig.LANGUAGE_RU, "UTF-8");
            String url = String.format("%s/data/2.5/forecast?lat=%.4f&lon=%.4f&appid=%s&units=%s&lang=%s",
                    ApiConfig.BASE_URL, lat, lon, ApiConfig.API_KEY,
                    ApiConfig.UNITS_METRIC, encodedLang);

            System.out.println("Запрос прогноза: lat=" + lat + ", lon=" + lon);
            System.out.println("URL прогноза: " + url);

            String result = executeGetRequest(url);

            if (result != null && result.contains("\"cnt\":")) {
                System.out.println("Прогноз успешно получен");
            } else if (result != null && result.contains("\"cod\":\"404\"")) {
                System.err.println("Прогноз не найден (404)");
            }

            return result;

        } catch (Exception e) {
            System.err.println("Ошибка при запросе прогноза: " + e.getMessage());
            e.printStackTrace();
            return null;
        }
    }

    /**
     * Получить погоду по названию города
     */
    public String getWeatherByCityName(String cityName) {
        try {
            String encodedCity = URLEncoder.encode(cityName, "UTF-8");
            String url = String.format("%s/data/2.5/weather?q=%s&appid=%s&units=%s&lang=%s",
                    ApiConfig.BASE_URL, encodedCity, ApiConfig.API_KEY,
                    ApiConfig.UNITS_METRIC, ApiConfig.LANGUAGE_RU);

            System.out.println("Запрос погоды по названию: " + cityName);
            return executeGetRequest(url);

        } catch (Exception e) {
            System.err.println("Ошибка при запросе погоды по имени: " + e.getMessage());
            return null;
        }
    }

    /**
     * Проверка соединения с API
     */
    public boolean testConnection() {
        try {
            String testCity = "London";
            String encodedCity = URLEncoder.encode(testCity, "UTF-8");
            String url = String.format("%s/data/2.5/weather?q=%s&appid=%s",
                    ApiConfig.BASE_URL, encodedCity, ApiConfig.API_KEY);

            System.out.println("Тестирование соединения с API...");

            HttpURLConnection connection = (HttpURLConnection) new URL(url).openConnection();
            connection.setRequestMethod("GET");
            connection.setConnectTimeout(5000);

            int responseCode = connection.getResponseCode();
            boolean success = responseCode == 200;

            System.out.println("Тест соединения: " + (success ? "УСПЕХ" : "ОШИБКА (код: " + responseCode + ")"));
            return success;

        } catch (Exception e) {
            System.err.println("Тест соединения провален: " + e.getMessage());
            return false;
        }
    }
}