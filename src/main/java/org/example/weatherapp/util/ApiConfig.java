package org.example.weatherapp.util;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Конфигурация для работы с OpenWeatherMap API
 */
public class ApiConfig {
    private static final Logger logger = LoggerFactory.getLogger(ApiConfig.class);

    // Конфигурация API
    public static final String API_KEY = "222551e0a67edb6a50c27d0d37d1e122";
    public static final String BASE_URL = "https://api.openweathermap.org";
    public static final String CURRENT_WEATHER_URL = BASE_URL + "/data/2.5/weather";
    public static final String FORECAST_URL = BASE_URL + "/data/2.5/forecast";
    public static final String DAILY_FORECAST_URL = BASE_URL + "/data/2.5/forecast/daily";
    public static final String GEOCODING_URL = BASE_URL + "/geo/1.0/direct";
    public static final String UNITS_METRIC = "metric";
    public static final String UNITS_IMPERIAL = "imperial";
    public static final String LANGUAGE_RU = "ru";

    // Лимиты API
    public static final int CACHE_DURATION_MINUTES = 10;
    public static final int MAX_AUTOCOMPLETE_RESULTS = 5;
    public static final int FORECAST_DAYS = 4;

    /**
     * Проверка валидности API ключа
     */
    public static boolean isApiKeyValid() {
        if (API_KEY == null || API_KEY.trim().isEmpty()) {
            logger.error("API ключ не настроен");
            return false;
        }

        if (API_KEY.equals("your_api_key_here")) {
            logger.error("API ключ установлен по умолчанию. Пожалуйста, замените его");
            return false;
        }

        logger.info("API ключ проверен (первые 8 символов): {}...",
                API_KEY.substring(0, Math.min(8, API_KEY.length())));
        return true;
    }

    /**
     * Получить URL для текущей погоды
     */
    public static String getCurrentWeatherUrl(double lat, double lon, String units, String lang) {
        return String.format("%s?lat=%.4f&lon=%.4f&appid=%s&units=%s&lang=%s",
                CURRENT_WEATHER_URL, lat, lon, API_KEY, units, lang);
    }

    /**
     * Получить URL для прогноза на 4 дня
     */
    public static String getForecastUrl(double lat, double lon, String units, String lang) {
        return String.format("%s?lat=%.4f&lon=%.4f&cnt=%d&appid=%s&units=%s&lang=%s",
                FORECAST_URL, lat, lon, FORECAST_DAYS, API_KEY, units, lang);
    }

    /**
     * Получить URL для прогноза (daily)
     */
    public static String getDailyForecastUrl(double lat, double lon, String units, String lang, int days) {
        return String.format("%s?lat=%.4f&lon=%.4f&cnt=%d&appid=%s&units=%s&lang=%s",
                DAILY_FORECAST_URL, lat, lon, days, API_KEY, units, lang);
    }

    /**
     * Получить URL для геокодирования (автодополнение)
     */
    public static String getGeocodingUrl(String cityName, int limit) {
        return String.format("%s?q=%s&limit=%d&appid=%s",
                GEOCODING_URL, cityName, limit, API_KEY);
    }
}