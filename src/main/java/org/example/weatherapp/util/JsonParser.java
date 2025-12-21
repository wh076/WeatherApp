package org.example.weatherapp.util;

import com.google.gson.*;
import org.example.weatherapp.model.City;
import org.example.weatherapp.model.WeatherData;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * Парсер JSON ответов от OpenWeatherMap API
 */
public class JsonParser {
    private static final Gson gson = new Gson();
    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("HH:mm");

    /**
     * Парсинг данных текущей погоды
     */
    public static WeatherData parseCurrentWeather(String json, City city) {
        System.out.println("Парсинг текущей погоды для города: " + city.getName());

        try {
            JsonObject root = gson.fromJson(json, JsonObject.class);

            WeatherData weatherData = new WeatherData();
            weatherData.setCity(city);
            weatherData.setTimestamp(LocalDateTime.now());

            // Основные данные
            JsonObject main = root.getAsJsonObject("main");
            weatherData.setTemperature(main.get("temp").getAsDouble());
            weatherData.setFeelsLike(main.get("feels_like").getAsDouble());
            weatherData.setTempMin(main.get("temp_min").getAsDouble());
            weatherData.setTempMax(main.get("temp_max").getAsDouble());
            weatherData.setPressure(main.get("pressure").getAsDouble());
            weatherData.setHumidity(main.get("humidity").getAsInt());

            // Видимость
            if (root.has("visibility")) {
                weatherData.setVisibility(root.get("visibility").getAsInt() / 1000); // Конвертируем в км
            }

            // Ветер
            JsonObject wind = root.getAsJsonObject("wind");
            weatherData.setWindSpeed(wind.get("speed").getAsDouble());
            if (wind.has("deg")) {
                weatherData.setWindDirection(getWindDirection(wind.get("deg").getAsDouble()));
            }

            // Облачность
            JsonObject clouds = root.getAsJsonObject("clouds");
            weatherData.setCloudiness(clouds.get("all").getAsInt());

            // Погодные условия
            JsonArray weatherArray = root.getAsJsonArray("weather");
            JsonObject weather = weatherArray.get(0).getAsJsonObject();
            weatherData.setDescription(weather.get("description").getAsString());
            weatherData.setIconCode(weather.get("icon").getAsString());

            // Восход и закат
            JsonObject sys = root.getAsJsonObject("sys");
            long sunriseTime = sys.get("sunrise").getAsLong();
            long sunsetTime = sys.get("sunset").getAsLong();

            weatherData.setSunrise(formatUnixTime(sunriseTime));
            weatherData.setSunset(formatUnixTime(sunsetTime));

            System.out.println("Погода успешно распарсена для " + city.getName());
            return weatherData;

        } catch (Exception e) {
            System.err.println("Ошибка парсинга JSON погоды: " + e.getMessage());
            System.err.println("JSON: " + (json != null ? json.substring(0, Math.min(200, json.length())) : "null"));
            throw new RuntimeException("Не удалось распарсить данные погоды", e);
        }
    }

    /**
     * Парсинг списка городов для автодополнения
     */
    public static List<City> parseCityList(String json) {
        System.out.println("Парсинг списка городов из JSON");
        List<City> cities = new ArrayList<>();

        try {
            // Проверяем, не пустой ли ответ
            if (json == null || json.isEmpty() || json.equals("[]")) {
                System.out.println("Пустой ответ при поиске городов");
                return cities;
            }

            JsonArray cityArray = gson.fromJson(json, JsonArray.class);

            System.out.println("Найден массив из " + cityArray.size() + " элементов");

            for (JsonElement element : cityArray) {
                JsonObject cityObj = element.getAsJsonObject();

                City city = new City();

                // Извлекаем имя города
                if (cityObj.has("name")) {
                    city.setName(cityObj.get("name").getAsString());
                } else {
                    continue; // Пропускаем города без имени
                }

                // Страна
                if (cityObj.has("country")) {
                    String country = cityObj.get("country").getAsString();
                    city.setCountry(country);

                    // Устанавливаем countryCode (первые 2 буквы страны)
                    if (country.length() >= 2) {
                        city.setCountryCode(country.substring(0, 2).toUpperCase());
                    } else {
                        city.setCountryCode(country.toUpperCase());
                    }
                }

                // Штат/регион (если есть)
                if (cityObj.has("state")) {
                    JsonElement stateElement = cityObj.get("state");
                    if (!stateElement.isJsonNull()) {
                        city.setState(stateElement.getAsString());
                    }
                }

                // Координаты
                if (cityObj.has("lat")) {
                    city.setLatitude(cityObj.get("lat").getAsDouble());
                }

                if (cityObj.has("lon")) {
                    city.setLongitude(cityObj.get("lon").getAsDouble());
                }

                // Логируем найденный город
                System.out.println("Найден город: " + city.getName() + ", " +
                        city.getCountryCode() + ", lat=" + city.getLatitude() +
                        ", lon=" + city.getLongitude());

                cities.add(city);
            }

            System.out.println("Успешно распарсено " + cities.size() + " городов");
            return cities;

        } catch (Exception e) {
            System.err.println("Ошибка парсинга списка городов: " + e.getMessage());
            System.err.println("JSON: " + (json != null ? json.substring(0, Math.min(200, json.length())) : "null"));
            return new ArrayList<>();
        }
    }

    /**
     * Преобразование направления ветра из градусов в текст
     */
    private static String getWindDirection(double degrees) {
        String[] directions = {"С", "СВ", "В", "ЮВ", "Ю", "ЮЗ", "З", "СЗ"};
        int index = (int) Math.round((degrees % 360) / 45);
        return directions[index % 8];
    }

    /**
     * Форматирование Unix времени в читаемый формат
     */
    private static String formatUnixTime(long unixTime) {
        try {
            LocalDateTime dateTime = LocalDateTime.ofInstant(
                    Instant.ofEpochSecond(unixTime),
                    ZoneId.systemDefault()
            );
            return dateTime.format(TIME_FORMATTER);
        } catch (Exception e) {
            System.err.println("Ошибка форматирования времени: " + e.getMessage());
            return "--:--";
        }
    }
}