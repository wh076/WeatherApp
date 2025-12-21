package org.example.weatherapp.util;

import com.google.gson.*;
import org.example.weatherapp.model.City;
import org.example.weatherapp.model.Forecast;
import org.example.weatherapp.model.WeatherData;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * Парсер JSON ответов от OpenWeatherMap API
 */
public class JsonParser {
    private static final Logger logger = LoggerFactory.getLogger(JsonParser.class);
    private static final Gson gson = new Gson();
    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("HH:mm");

    /**
     * Парсинг данных текущей погоды
     */
    public static WeatherData parseCurrentWeather(String json, City city) {
        logger.debug("Парсинг текущей погоды для города: {}", city.getName());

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

            logger.info("Погода успешно распарсена: {}", weatherData.toString());
            return weatherData;

        } catch (Exception e) {
            logger.error("Ошибка парсинга JSON погоды: {}", e.getMessage());
            throw new RuntimeException("Не удалось распарсить данные погоды", e);
        }
    }

    /**
     * Парсинг прогноза погоды на 4 дня
     */
    public static List<Forecast> parseForecast(String json) {
        logger.debug("Парсинг прогноза погоды");
        List<Forecast> forecasts = new ArrayList<>();

        try {
            JsonObject root = gson.fromJson(json, JsonObject.class);
            JsonArray list = root.getAsJsonArray("list");

            // Берем первые 4 дня (один прогноз в день)
            for (int i = 0; i < Math.min(4, list.size()); i++) {
                JsonObject dayData = list.get(i).getAsJsonObject();

                Forecast forecast = new Forecast();

                // Дата - ИСПРАВЛЕННАЯ СТРОКА!
                long dt = dayData.get("dt").getAsLong();
                forecast.setDate(
                        Instant.ofEpochSecond(dt)         // Создаем Instant из timestamp
                                .atZone(ZoneId.systemDefault()) // Конвертируем в ZonedDateTime
                                .toLocalDate()                  // Получаем LocalDate
                );

                // Температуры
                JsonObject temp = dayData.getAsJsonObject("main");
                forecast.setTempDay(temp.get("temp").getAsDouble());
                forecast.setTempMin(temp.get("temp_min").getAsDouble());
                forecast.setTempMax(temp.get("temp_max").getAsDouble());

                // Ночная температура (приблизительно)
                if (temp.has("temp_night")) {
                    forecast.setTempNight(temp.get("temp_night").getAsDouble());
                } else {
                    // Если нет night температуры, используем min
                    forecast.setTempNight(temp.get("temp_min").getAsDouble());
                }

                forecast.setPressure(temp.get("pressure").getAsDouble());
                forecast.setHumidity(temp.get("humidity").getAsInt());

                // Ветер
                JsonObject wind = dayData.getAsJsonObject("wind");
                forecast.setWindSpeed(wind.get("speed").getAsDouble());
                if (wind.has("deg")) {
                    forecast.setWindDirection(getWindDirection(wind.get("deg").getAsDouble()));
                }

                // Осадки
                if (dayData.has("pop")) {
                    forecast.setPop(dayData.get("pop").getAsDouble());
                }

                if (dayData.has("rain")) {
                    JsonObject rain = dayData.getAsJsonObject("rain");
                    forecast.setPrecipitation(rain.get("3h").getAsDouble());
                } else if (dayData.has("snow")) {
                    JsonObject snow = dayData.getAsJsonObject("snow");
                    forecast.setPrecipitation(snow.get("3h").getAsDouble());
                }

                // Погодные условия
                JsonArray weatherArray = dayData.getAsJsonArray("weather");
                JsonObject weather = weatherArray.get(0).getAsJsonObject();
                forecast.setDescription(weather.get("description").getAsString());
                forecast.setIconCode(weather.get("icon").getAsString());

                forecasts.add(forecast);

                logger.debug("Прогноз добавлен: {}", forecast);
            }

            logger.info("Успешно распарсено {} прогнозов", forecasts.size());
            return forecasts;

        } catch (Exception e) {
            logger.error("Ошибка парсинга прогноза: {}", e.getMessage());
            // Возвращаем пустой список вместо исключения
            return new ArrayList<>();
        }
    }

    /**
     * Парсинг списка городов для автодополнения
     */
    public static List<City> parseCityList(String json) {
        logger.debug("Парсинг списка городов из JSON");
        List<City> cities = new ArrayList<>();

        try {
            JsonArray cityArray = gson.fromJson(json, JsonArray.class);

            for (JsonElement element : cityArray) {
                JsonObject cityObj = element.getAsJsonObject();

                City city = new City();
                city.setName(cityObj.get("name").getAsString());

                if (cityObj.has("country")) {
                    city.setCountry(cityObj.get("country").getAsString());
                }

                if (cityObj.has("country_code")) {
                    city.setCountryCode(cityObj.get("country_code").getAsString());
                } else {
                    // Если нет country_code, используем первые 2 буквы страны
                    if (city.getCountry() != null && city.getCountry().length() >= 2) {
                        city.setCountryCode(city.getCountry().substring(0, 2).toUpperCase());
                    }
                }

                city.setLatitude(cityObj.get("lat").getAsDouble());
                city.setLongitude(cityObj.get("lon").getAsDouble());

                cities.add(city);
            }

            logger.info("Найдено городов: {}", cities.size());
            return cities;

        } catch (Exception e) {
            logger.error("Ошибка парсинга списка городов: {}", e.getMessage());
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
            logger.error("Ошибка форматирования времени: {}", e.getMessage());
            return "--:--";
        }
    }
}