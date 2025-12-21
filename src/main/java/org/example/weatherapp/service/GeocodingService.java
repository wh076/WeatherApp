package org.example.weatherapp.service;

import org.example.weatherapp.model.City;
import org.example.weatherapp.util.ApiConfig;
import org.example.weatherapp.util.HttpClient;
import org.example.weatherapp.util.JsonParser;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;

/**
 * Сервис для геокодирования (поиск городов по названию)
 */
public class GeocodingService {
    private static final Logger logger = LoggerFactory.getLogger(GeocodingService.class);
    private static final Logger userLogger = LoggerFactory.getLogger("USER");

    public GeocodingService() {
        logger.info("GeocodingService инициализирован");
    }

    /**
     * Поиск городов по названию (автодополнение)
     */
    public List<City> searchCities(String query, int limit) {
        logger.debug("Поиск городов для запроса: '{}', лимит: {}", query, limit);
        userLogger.info("Поиск города: {}", query);

        if (query == null || query.trim().isEmpty()) {
            logger.warn("Пустой запрос поиска");
            return new ArrayList<>();
        }

        try {
            // Формируем URL для запроса
            String url = ApiConfig.getGeocodingUrl(query.trim(), limit);
            logger.debug("URL геокодирования: {}", url);

            // Выполняем запрос
            String jsonResponse = HttpClient.get(url);

            // Парсим ответ
            List<City> cities = JsonParser.parseCityList(jsonResponse);

            if (cities.isEmpty()) {
                logger.warn("Городы не найдены для запроса: {}", query);
                userLogger.warn("Город '{}' не найден", query);
            } else {
                logger.info("Найдено {} городов для запроса '{}'", cities.size(), query);
                userLogger.info("Найдено {} вариантов", cities.size());
            }

            return cities;

        } catch (Exception e) {
            logger.error("Ошибка поиска городов для '{}': {}", query, e.getMessage());
            userLogger.error("Ошибка при поиске города");
            return new ArrayList<>();
        }
    }

    /**
     * Получить список городов для автодополнения
     */
    public List<String> getCitySuggestions(String query) {
        logger.debug("Получение предложений для: {}", query);

        List<City> cities = searchCities(query, ApiConfig.MAX_AUTOCOMPLETE_RESULTS);
        List<String> suggestions = new ArrayList<>();

        for (City city : cities) {
            suggestions.add(city.toString()); // Используем toString() формат "Город, Страна"
        }

        logger.debug("Сгенерировано {} предложений", suggestions.size());
        return suggestions;
    }

    /**
     * Получить конкретный город по точному названию
     */
    public City getCityByName(String cityName, String countryCode) {
        logger.debug("Поиск города: {}, {}", cityName, countryCode);

        List<City> cities = searchCities(cityName, 10);

        for (City city : cities) {
            if (city.getName().equalsIgnoreCase(cityName)) {
                if (countryCode == null ||
                        (city.getCountryCode() != null && city.getCountryCode().equalsIgnoreCase(countryCode))) {
                    logger.info("Найден город: {}", city);
                    return city;
                }
            }
        }

        logger.warn("Город не найден: {}, {}", cityName, countryCode);
        return null;
    }

    /**
     * Тестирование сервиса геокодирования
     */
    public boolean testGeocoding() {
        logger.info("Тестирование сервиса геокодирования...");

        try {
            List<City> cities = searchCities("Moscow", 1);

            if (!cities.isEmpty()) {
                logger.info("Геокодирование работает: найдено {} городов", cities.size());
                return true;
            } else {
                logger.error("Геокодирование не вернуло результатов");
                return false;
            }

        } catch (Exception e) {
            logger.error("Ошибка тестирования геокодирования: {}", e.getMessage());
            return false;
        }
    }
}