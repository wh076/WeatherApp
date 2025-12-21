package org.example.weatherapp.service;

import org.example.weatherapp.model.City;
import org.example.weatherapp.model.WeatherData;
import org.example.weatherapp.util.ApiClient;
import org.example.weatherapp.util.JsonParser;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class WeatherService {
    private final ApiClient apiClient;

    public WeatherService() {
        this.apiClient = new ApiClient();
        System.out.println("WeatherService инициализирован");
    }

    /**
     * Получить погоду для города
     */
    public Optional<WeatherData> getWeatherForCity(String cityName, String countryCode) {
        try {
            System.out.println("Поиск погоды для города: " + cityName + ", страна: " + countryCode);

            // 1. Сначала ищем координаты города через геокодинг
            List<City> cities = searchCities(cityName);

            if (cities.isEmpty()) {
                System.err.println("Город '" + cityName + "' не найден через геокодинг");

                // Пробуем прямой запрос погоды по имени города
                System.out.println("Пробуем прямой запрос погоды для: " + cityName);
                return getWeatherDirectly(cityName, countryCode);
            }

            // 2. Выбираем город с учетом кода страны
            City selectedCity = selectCityFromList(cities, countryCode, cityName);

            if (selectedCity == null) {
                System.err.println("Не удалось выбрать подходящий город из списка");
                return Optional.empty();
            }

            // 3. Получаем погоду по координатам
            System.out.println("Запрашиваем погоду для: " + selectedCity.getName() +
                    ", lat=" + selectedCity.getLatitude() + ", lon=" + selectedCity.getLongitude());

            String weatherJson = apiClient.getWeatherByCoords(
                    selectedCity.getLatitude(),
                    selectedCity.getLongitude()
            );

            if (weatherJson == null || weatherJson.isEmpty()) {
                System.err.println("Не удалось получить данные о погоде для " + selectedCity.getName());
                return Optional.empty();
            }

            // 4. Парсим данные
            WeatherData weatherData = JsonParser.parseCurrentWeather(weatherJson, selectedCity);
            System.out.println("Погода успешно получена для: " + selectedCity.getName());
            return Optional.of(weatherData);

        } catch (Exception e) {
            System.err.println("Ошибка при получении погоды: " + e.getMessage());
            e.printStackTrace();
            return Optional.empty();
        }
    }

    /**
     * Поиск городов по названию
     */
    public List<City> searchCities(String query) {
        try {
            System.out.println("Поиск городов по запросу: '" + query + "'");

            if (query == null || query.trim().isEmpty()) {
                System.out.println("Пустой запрос для поиска городов");
                return new ArrayList<>();
            }

            String json = apiClient.searchCities(query);

            if (json == null || json.isEmpty()) {
                System.out.println("Пустой ответ от API при поиске городов");
                return new ArrayList<>();
            }

            List<City> cities = JsonParser.parseCityList(json);
            System.out.println("Найдено " + cities.size() + " городов для запроса '" + query + "'");
            return cities;

        } catch (Exception e) {
            System.err.println("Ошибка при поиске городов: " + e.getMessage());
            return new ArrayList<>();
        }
    }

    /**
     * Прямой запрос погоды по имени города
     */
    private Optional<WeatherData> getWeatherDirectly(String cityName, String countryCode) {
        try {
            String weatherJson = apiClient.getWeatherByCityName(cityName);

            if (weatherJson == null || weatherJson.isEmpty()) {
                return Optional.empty();
            }

            // Создаем временный объект города
            City city = new City();
            city.setName(cityName);
            city.setCountryCode(countryCode != null ? countryCode : "Unknown");

            WeatherData weatherData = JsonParser.parseCurrentWeather(weatherJson, city);
            System.out.println("Погода получена через прямой запрос для: " + cityName);
            return Optional.of(weatherData);

        } catch (Exception e) {
            System.err.println("Ошибка при прямом запросе погоды: " + e.getMessage());
            return Optional.empty();
        }
    }

    /**
     * Выбор города из списка с учетом кода страны
     */
    private City selectCityFromList(List<City> cities, String countryCode, String originalQuery) {
        System.out.println("Выбор города из " + cities.size() + " вариантов, код страны: " + countryCode);

        // Если код страны не указан, берем первый город
        if (countryCode == null || countryCode.isEmpty()) {
            City city = cities.get(0);
            System.out.println("Код страны не указан, выбираем первый город: " +
                    city.getName() + ", " + city.getCountryCode());
            return city;
        }

        // Ищем город с точным совпадением кода страны
        for (City city : cities) {
            if (city.getCountryCode() != null &&
                    city.getCountryCode().equalsIgnoreCase(countryCode)) {
                System.out.println("Найден город с нужным кодом страны: " +
                        city.getName() + ", " + city.getCountryCode());
                return city;
            }
        }

        // Ищем город, где название точно совпадает с запросом
        for (City city : cities) {
            if (city.getName().equalsIgnoreCase(originalQuery)) {
                System.out.println("Найден город с точным совпадением имени: " +
                        city.getName() + ", " + city.getCountryCode());
                return city;
            }
        }

        // Если ничего не нашли, берем первый город
        City city = cities.get(0);
        System.out.println("Не найден город с кодом страны '" + countryCode +
                "', выбираем первый: " + city.getName() + ", " + city.getCountryCode());
        return city;
    }

    /**
     * Проверка соединения с API
     */
    public boolean testConnection() {
        return apiClient.testConnection();
    }
}