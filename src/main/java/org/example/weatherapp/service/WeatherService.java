package org.example.weatherapp.service;

import org.example.weatherapp.exception.CityNotFoundException;
import org.example.weatherapp.exception.WeatherApiException;
import org.example.weatherapp.model.City;
import org.example.weatherapp.model.Forecast;
import org.example.weatherapp.model.WeatherData;
import org.example.weatherapp.util.ApiClient;
import org.example.weatherapp.util.JsonParser;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class WeatherService {

    private static final Logger logger = LoggerFactory.getLogger(WeatherService.class);
    private final ApiClient apiClient;
    private final DatabaseService dbService;
    private final GeocodingService geocodingService;

    public WeatherService() {
        this.apiClient = new ApiClient();
        this.dbService = new DatabaseService();
        this.geocodingService = new GeocodingService();
        logger.info("WeatherService инициализирован");
    }

    /**
     * Получает текущую погоду для указанного города.
     * Работает в офлайн-режиме, если город и данные есть в локальной БД.
     */
    public Optional<WeatherData> getWeatherForCity(String cityName, String countryCode) {
        if (cityName == null || cityName.trim().isEmpty()) {
            throw new IllegalArgumentException("Название города не может быть пустым");
        }

        try {
            logger.info("Запрос погоды для города: {}{}", cityName,
                    countryCode != null ? ", " + countryCode : "");

            // 1. Пытаемся найти город в локальной БД (работает без интернета!)
            City localCity = dbService.getCityByNameAndCountry(cityName, countryCode);
            if (localCity != null) {
                logger.debug("Город '{}' найден в локальной базе данных", cityName);

                // 2. Проверяем кэш погоды для этого города
                String cachedJson = dbService.getWeatherCache(localCity.getId());
                if (cachedJson != null && !cachedJson.trim().isEmpty()) {
                    logger.info("✅ Используем кэшированные данные (офлайн-режим) для: {}", cityName);
                    WeatherData cachedData = JsonParser.parseCurrentWeather(cachedJson, localCity);
                    return Optional.of(cachedData);
                } else {
                    logger.warn("Город '{}' есть в БД, но кэш отсутствует или устарел", cityName);
                }
            }

            // 3. Город не найден в БД или кэш устарел → нужен интернет
            logger.info("Запрос к Geocoding API для: {}", cityName);
            List<City> cities = geocodingService.searchCities(cityName, 5);
            if (cities == null || cities.isEmpty()) {
                throw new CityNotFoundException("Город не найден: " + cityName);
            }

            // 4. Выбираем подходящий город
            City selectedCity = selectCityFromList(cities, countryCode, cityName);
            if (selectedCity == null) {
                selectedCity = cities.get(0);
            }

            // 5. Сохраняем город в БД, если ещё не сохранён
            City existingInDb = dbService.getCityByNameAndCountry(
                    selectedCity.getName(),
                    selectedCity.getCountryCode()
            );
            int cityId;
            if (existingInDb != null) {
                cityId = existingInDb.getId();
            } else {
                dbService.saveCity(selectedCity);
                existingInDb = dbService.getCityByNameAndCountry(
                        selectedCity.getName(),
                        selectedCity.getCountryCode()
                );
                cityId = (existingInDb != null) ? existingInDb.getId() : -1;
                if (cityId == -1) {
                    throw new RuntimeException("Не удалось сохранить город в базу данных");
                }
            }

            // 6. Запрашиваем погоду через API
            logger.info("Запрос погоды через API для: {}", selectedCity.getName());
            String weatherJson = apiClient.getWeatherByCoords(
                    selectedCity.getLatitude(),
                    selectedCity.getLongitude()
            );

            if (weatherJson == null || weatherJson.trim().isEmpty()) {
                throw new WeatherApiException("Получен пустой или недействительный ответ от API");
            }

            // 7. Сохраняем в кэш
            dbService.saveWeatherCache(cityId, weatherJson);

            // 8. Парсим и возвращаем
            WeatherData weatherData = JsonParser.parseCurrentWeather(weatherJson, selectedCity);
            logger.info("Погода успешно получена и закэширована для: {}", selectedCity.getName());
            return Optional.of(weatherData);

        } catch (CityNotFoundException | WeatherApiException e) {
            logger.warn("Бизнес-ошибка при получении погоды: {}", e.getMessage());
            throw e;
        } catch (Exception e) {
            logger.error("Неожиданная ошибка в getWeatherForCity", e);
            return Optional.empty();
        }
    }

    /**
     * Получает прогноз погоды на 4 дня (без текущего дня)
     */
    public List<Forecast> getForecastForCity(City city) {
        if (city == null) {
            logger.warn("Прогноз запрошен для null-города");
            return new ArrayList<>();
        }

        try {
            // 1. Ищем город в БД, чтобы получить cityId
            City dbCity = dbService.getCityByNameAndCountry(city.getName(), city.getCountryCode());
            int cityId = dbCity != null ? dbCity.getId() : -1;

            // 2. Проверяем кэш прогноза (если город известен)
            if (cityId != -1) {
                String cachedForecastJson = dbService.getForecastCache(cityId);
                if (cachedForecastJson != null && !cachedForecastJson.trim().isEmpty()) {
                    logger.info("✅ Используем кэш прогноза (офлайн) для: {}", city.getName());
                    return JsonParser.parseForecast(cachedForecastJson);
                }
            }

            // 3. Запрашиваем у API
            logger.info("Запрос прогноза для: {}", city.getName());
            String forecastJson = apiClient.getForecast(city.getLatitude(), city.getLongitude());

            if (forecastJson == null || forecastJson.isEmpty()) {
                logger.error("Пустой ответ при запросе прогноза");
                return new ArrayList<>();
            }

            // 4. Сохраняем в кэш (только если город известен)
            if (cityId != -1) {
                dbService.saveForecastCache(cityId, forecastJson);
            }

            List<Forecast> forecasts = JsonParser.parseForecast(forecastJson);
            logger.info("Прогноз получен: {} дней", forecasts.size());
            return forecasts;

        } catch (Exception e) {
            logger.error("Ошибка при получении прогноза", e);
            return new ArrayList<>();
        }
    }

    /**
     * Поиск городов для автодополнения
     */
    public List<City> searchCities(String query) {
        try {
            return geocodingService.searchCities(query, 5);
        } catch (Exception e) {
            logger.error("Ошибка при поиске городов", e);
            return new ArrayList<>();
        }
    }

    /**
     * Выбор города из списка с учётом кода страны
     */
    private City selectCityFromList(List<City> cities, String countryCode, String originalQuery) {
        if (countryCode != null && !countryCode.isEmpty()) {
            for (City city : cities) {
                if (city.getCountryCode() != null &&
                        city.getCountryCode().equalsIgnoreCase(countryCode)) {
                    return city;
                }
            }
        }
        return null;
    }

    /**
     * Проверка соединения с OpenWeatherMap API
     */
    public boolean testConnection() {
        return apiClient.testConnection();
    }
}