package org.example.weatherapp.util;

import com.google.gson.*;
import org.example.weatherapp.model.City;
import org.example.weatherapp.model.Forecast;
import org.example.weatherapp.model.WeatherData;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.*;

/**
 * Парсер JSON-ответов от OpenWeatherMap API
 */
public class JsonParser {

    private static final Gson gson = new Gson();
    private static final ZoneId UTC_ZONE = ZoneId.of("UTC");

    /**
     * Парсинг текущей погоды
     */
    public static WeatherData parseCurrentWeather(String json, City city) {
        try {
            JsonObject root = gson.fromJson(json, JsonObject.class);
            WeatherData weatherData = new WeatherData();
            weatherData.setCity(city);
            weatherData.setTimestamp(LocalDateTime.now());

            JsonObject main = root.getAsJsonObject("main");
            weatherData.setTemperature(main.get("temp").getAsDouble());
            weatherData.setFeelsLike(main.get("feels_like").getAsDouble());
            weatherData.setTempMin(main.get("temp_min").getAsDouble());
            weatherData.setTempMax(main.get("temp_max").getAsDouble());
            weatherData.setPressure(main.get("pressure").getAsDouble());
            weatherData.setHumidity(main.get("humidity").getAsInt());

            if (root.has("visibility")) {
                weatherData.setVisibility(root.get("visibility").getAsInt() / 1000.0);
            }

            JsonObject wind = root.getAsJsonObject("wind");
            if (wind != null) {
                weatherData.setWindSpeed(wind.get("speed").getAsDouble());
                if (wind.has("deg")) {
                    weatherData.setWindDirection(getWindDirection(wind.get("deg").getAsDouble()));
                }
            }

            weatherData.setCloudiness(root.getAsJsonObject("clouds").get("all").getAsInt());

            JsonArray weatherArray = root.getAsJsonArray("weather");
            JsonObject weather = weatherArray.get(0).getAsJsonObject();
            weatherData.setDescription(weather.get("description").getAsString());
            weatherData.setIconCode(weather.get("icon").getAsString());

            JsonObject sys = root.getAsJsonObject("sys");
            long sunrise = sys.get("sunrise").getAsLong();
            long sunset = sys.get("sunset").getAsLong();
            weatherData.setSunrise(formatUnixTime(sunrise));
            weatherData.setSunset(formatUnixTime(sunset));

            return weatherData;
        } catch (Exception e) {
            System.err.println("Ошибка парсинга текущей погоды: " + e.getMessage());
            throw new RuntimeException("Не удалось распарсить данные погоды", e);
        }
    }

    /**
     * Парсинг прогноза на 4 дня
     */
    public static List<Forecast> parseForecast(String json) {
        List<Forecast> forecasts = new ArrayList<>();
        try {
            JsonObject root = gson.fromJson(json, JsonObject.class);

            if (root.has("cod") && !root.get("cod").getAsString().equals("200")) {
                System.err.println("Ошибка API: " + root.get("message").getAsString());
                return forecasts;
            }

            JsonArray list = root.getAsJsonArray("list");
            if (list == null || list.isEmpty()) return forecasts;

            // Сегодняшняя дата по UTC
            LocalDate today = LocalDate.now(UTC_ZONE);

            // Карта: дата → прогноз
            Map<LocalDate, Forecast> dailyMap = new LinkedHashMap<>();

            for (JsonElement element : list) {
                JsonObject item = element.getAsJsonObject();
                long dt = item.get("dt").getAsLong();
                LocalDateTime dateTime = LocalDateTime.ofInstant(Instant.ofEpochSecond(dt), UTC_ZONE);
                LocalDate date = dateTime.toLocalDate();

                // Пропускаем сегодня
                if (date.isBefore(today) || date.equals(today)) continue;

                // Если уже есть прогноз на этот день — пропускаем
                if (dailyMap.containsKey(date)) continue;

                // Создаём новый прогноз
                Forecast forecast = new Forecast();
                forecast.setDate(date);

                JsonObject main = item.getAsJsonObject("main");
                forecast.setTempDay(main.get("temp").getAsDouble());
                forecast.setTempNight(main.get("temp").getAsDouble()); // Можно уточнить по времени, но для простоты — same
                forecast.setTempMin(main.get("temp_min").getAsDouble());
                forecast.setTempMax(main.get("temp_max").getAsDouble());
                forecast.setHumidity(main.get("humidity").getAsInt());
                forecast.setPressure(main.get("pressure").getAsDouble());

                // Ветер
                JsonObject wind = item.getAsJsonObject("wind");
                if (wind != null) {
                    forecast.setWindSpeed(wind.get("speed").getAsDouble());
                    if (wind.has("deg")) {
                        forecast.setWindDirection(getWindDirection(wind.get("deg").getAsDouble()));
                    }
                }

                // Осадки
                double precip = 0.0;
                if (item.has("rain")) {
                    JsonObject rain = item.getAsJsonObject("rain");
                    if (rain.has("3h")) precip += rain.get("3h").getAsDouble();
                }
                if (item.has("snow")) {
                    JsonObject snow = item.getAsJsonObject("snow");
                    if (snow.has("3h")) precip += snow.get("3h").getAsDouble();
                }
                forecast.setPrecipitation(precip);

                // Вероятность осадков
                if (item.has("pop")) {
                    forecast.setPop(item.get("pop").getAsDouble());
                }

                // Погода
                JsonArray weatherArr = item.getAsJsonArray("weather");
                if (!weatherArr.isEmpty()) {
                    JsonObject weather = weatherArr.get(0).getAsJsonObject();
                    forecast.setDescription(weather.get("description").getAsString());
                    forecast.setIconCode(weather.get("icon").getAsString());
                }

                dailyMap.put(date, forecast);
            }

            // Берём первые 4 дня
            List<LocalDate> sortedDates = new ArrayList<>(dailyMap.keySet());
            sortedDates.sort(LocalDate::compareTo);

            for (int i = 0; i < Math.min(4, sortedDates.size()); i++) {
                forecasts.add(dailyMap.get(sortedDates.get(i)));
            }

            return forecasts;
        } catch (Exception e) {
            System.err.println("Ошибка парсинга прогноза: " + e.getMessage());
            e.printStackTrace();
            return forecasts;
        }
    }

    /**
     * Парсинг списка городов (автодополнение)
     */
    public static List<City> parseCityList(String json) {
        List<City> cities = new ArrayList<>();
        try {
            if (json == null || json.trim().isEmpty() || "[]".equals(json)) {
                return cities;
            }
            JsonArray array = gson.fromJson(json, JsonArray.class);
            for (JsonElement el : array) {
                JsonObject obj = el.getAsJsonObject();
                City city = new City();
                city.setName(obj.get("name").getAsString());
                if (obj.has("country")) {
                    city.setCountryCode(obj.get("country").getAsString());
                }
                if (obj.has("state")) {
                    city.setState(obj.get("state").getAsString());
                }
                city.setLatitude(obj.get("lat").getAsDouble());
                city.setLongitude(obj.get("lon").getAsDouble());
                cities.add(city);
            }
            return cities;
        } catch (Exception e) {
            System.err.println("Ошибка парсинга списка городов: " + e.getMessage());
            return cities;
        }
    }

    /**
     * Преобразование градусов ветра в направление
     */
    private static String getWindDirection(double degrees) {
        String[] directions = {"С", "СВ", "В", "ЮВ", "Ю", "ЮЗ", "З", "СЗ"};
        int index = (int) Math.round(degrees / 45) % 8;
        return directions[index];
    }

    /**
     * Форматирование Unix-времени в "HH:mm"
     */
    private static String formatUnixTime(long unixTime) {
        try {
            LocalDateTime dt = LocalDateTime.ofInstant(Instant.ofEpochSecond(unixTime), ZoneId.systemDefault());
            return dt.format(DateTimeFormatter.ofPattern("HH:mm"));
        } catch (Exception e) {
            return "--:--";
        }
    }
}