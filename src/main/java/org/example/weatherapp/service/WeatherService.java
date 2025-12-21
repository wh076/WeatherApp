package org.example.weatherapp.service;

import org.example.weatherapp.exception.WeatherApiException;
import org.example.weatherapp.model.City;
import org.example.weatherapp.model.Forecast;
import org.example.weatherapp.model.WeatherData;
import org.example.weatherapp.util.ApiConfig;
import org.example.weatherapp.util.HttpClient;
import org.example.weatherapp.util.JsonParser;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;

/**
 * Основной сервис для работы с погодными данными
 */
public class WeatherService {
    private static final Logger logger = LoggerFactory.getLogger(WeatherService.class);
    private static final Logger userLogger = LoggerFactory.getLogger("USER");

    private final DatabaseService databaseService;
    private final GeocodingService geocodingService;

    public WeatherService(DatabaseService databaseService, GeocodingService geocodingService) {
        this.databaseService = databaseService;
        this.geocodingService = geocodingService;
        logger.info("WeatherService инициализирован");
    }

    /**
     * Получить текущую погоду для города
     */
    public WeatherData getCurrentWeather(City city) throws WeatherApiException {
        userLogger.info("Запрос погоды для города: {}", city.getName());
        logger.debug("Получение погоды для: {}", city);

        try {
            // Проверяем кэш в БД (позже реализуем)
            // TODO: Добавить проверку кэша

            // Получаем данные из API
            String url = ApiConfig.getCurrentWeatherUrl(
                    city.getLatitude(),
                    city.getLongitude(),
                    ApiConfig.UNITS_METRIC,
                    ApiConfig.LANGUAGE_RU
            );

            logger.debug("Запрос к API: {}", url);
            String jsonResponse = HttpClient.get(url);

            // Парсим ответ
            WeatherData weatherData = JsonParser.parseCurrentWeather(jsonResponse, city);

            // Сохраняем в историю поиска
            databaseService.saveSearchHistory(city.getName());

            userLogger.info("Погода получена: {}°C, {}",
                    weatherData.getTemperature(), weatherData.getDescription());

            return weatherData;

        } catch (Exception e) {
            logger.error("Ошибка получения погоды для {}: {}", city.getName(), e.getMessage());
            userLogger.error("Не удалось получить погоду для {}", city.getName());
            throw new WeatherApiException("Ошибка получения данных погоды для " + city.getName(), e);
        }
    }

    /**
     * Получить прогноз погоды на 4 дня для города
     */
    public List<Forecast> get4DayForecast(City city) throws WeatherApiException {
        userLogger.info("Запрос прогноза для города: {}", city.getName());
        logger.debug("Получение прогноза для: {}", city);

        try {
            // Получаем данные из API
            String url = ApiConfig.getForecastUrl(
                    city.getLatitude(),
                    city.getLongitude(),
                    ApiConfig.UNITS_METRIC,
                    ApiConfig.LANGUAGE_RU
            );

            logger.debug("Запрос прогноза к API: {}", url);
            String jsonResponse = HttpClient.get(url);

            // Парсим ответ
            List<Forecast> forecasts = JsonParser.parseForecast(jsonResponse);

            if (forecasts.isEmpty()) {
                logger.warn("Прогноз не получен для города: {}", city.getName());
                userLogger.warn("Прогноз не доступен для {}", city.getName());
            } else {
                logger.info("Получено {} прогнозов для {}", forecasts.size(), city.getName());
                userLogger.info("Прогноз получен на {} дней", forecasts.size());
            }

            return forecasts;

        } catch (Exception e) {
            logger.error("Ошибка получения прогноза для {}: {}", city.getName(), e.getMessage());
            userLogger.error("Не удалось получить прогноз для {}", city.getName());
            throw new WeatherApiException("Ошибка получения прогноза для " + city.getName(), e);
        }
    }

    /**
     * Получить текущую погоду по названию города
     */
    public WeatherData getCurrentWeather(String cityName) throws WeatherApiException {
        userLogger.info("Поиск погоды для: {}", cityName);

        try {
            // Ищем город через геокодирование
            List<City> cities = geocodingService.searchCities(cityName, 1);

            if (cities.isEmpty()) {
                logger.warn("Город не найден: {}", cityName);
                userLogger.warn("Город '{}' не найден", cityName);
                throw new WeatherApiException("Город не найден: " + cityName);
            }

            City city = cities.get(0);

            // Сохраняем город в БД
            databaseService.saveCity(city);

            return getCurrentWeather(city);

        } catch (Exception e) {
            logger.error("Ошибка получения погоды по названию: {}", e.getMessage());
            throw new WeatherApiException("Не удалось получить погоду для " + cityName, e);
        }
    }

    /**
     * Получить погоду и прогноз для города
     */
    public Object[] getWeatherWithForecast(City city) throws WeatherApiException {
        userLogger.info("Запрос погоды и прогноза для: {}", city.getName());

        try {
            // Получаем текущую погоду
            WeatherData currentWeather = getCurrentWeather(city);

            // Получаем прогноз
            List<Forecast> forecast = get4DayForecast(city);

            return new Object[] { currentWeather, forecast };

        } catch (Exception e) {
            logger.error("Ошибка получения полных данных для {}: {}", city.getName(), e.getMessage());
            throw new WeatherApiException("Не удалось получить полные данные для " + city.getName(), e);
        }
    }

    /**
     * Тестирование подключения к API
     */
    public boolean testApiConnection() {
        logger.info("Тестирование API соединения...");
        userLogger.info("Проверка соединения с сервисом погоды...");

        boolean apiOk = HttpClient.testApiConnection();

        if (apiOk) {
            logger.info("API тест пройден успешно");
            userLogger.info("Соединение с сервисом погоды установлено");
            return true;
        } else {
            logger.error("API тест не пройден");
            userLogger.error("Ошибка соединения с сервисом погоды");
            return false;
        }
    }

    /**
     * Получить погоду для последнего сохраненного города
     */
    public WeatherData getLastCityWeather() throws WeatherApiException {
        logger.info("Получение погоды для последнего города");

        City lastCity = databaseService.getLastCity();

        if (lastCity != null) {
            userLogger.info("Загружен последний город: {}", lastCity.getName());
            return getCurrentWeather(lastCity);
        } else {
            // Если нет сохраненных городов, используем город по умолчанию
            String defaultCityName = databaseService.getSetting("default_city");
            if (defaultCityName != null && !defaultCityName.isEmpty()) {
                userLogger.info("Используем город по умолчанию: {}", defaultCityName);
                return getCurrentWeather(defaultCityName);
            } else {
                userLogger.info("Используем Москву по умолчанию");
                return getCurrentWeather("Moscow");
            }
        }
    }
}