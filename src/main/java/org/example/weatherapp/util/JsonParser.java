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
 * Парсер JSON ответов от OpenWeatherMap API
 */
public class JsonParser {
    private static final Gson gson = new Gson();
    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("HH:mm");
    private static final ZoneId UTC_ZONE = ZoneId.of("UTC");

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
                weatherData.setVisibility(root.get("visibility").getAsInt() / 1000);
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
     * Парсинг прогноза на 4 дня
     */
    public static List<Forecast> parseForecast(String json) {
        System.out.println("Парсинг прогноза погоды");
        List<Forecast> forecasts = new ArrayList<>();

        try {
            JsonObject root = gson.fromJson(json, JsonObject.class);

            // Проверяем cod (код ответа)
            if (root.has("cod")) {
                String cod = root.get("cod").getAsString();
                if (!cod.equals("200") && !cod.equals("200")) {
                    System.err.println("Ошибка API прогноза: cod = " + cod);
                    if (root.has("message")) {
                        System.err.println("Сообщение: " + root.get("message").getAsString());
                    }
                    return forecasts;
                }
            }

            JsonArray list = root.getAsJsonArray("list");

            if (list == null || list.size() == 0) {
                System.err.println("Пустой список прогнозов");
                return forecasts;
            }

            System.out.println("Получено " + list.size() + " записей прогноза");

            // Используем Map для группировки по дням
            Map<LocalDate, DayForecastData> dailyData = new HashMap<>();

            // Обрабатываем все прогнозы
            for (int i = 0; i < list.size(); i++) {
                JsonObject forecastItem = list.get(i).getAsJsonObject();

                // Дата и время прогноза
                long dt = forecastItem.get("dt").getAsLong();
                LocalDateTime forecastDateTime = LocalDateTime.ofInstant(
                        Instant.ofEpochSecond(dt), UTC_ZONE
                );
                LocalDate forecastDate = forecastDateTime.toLocalDate();

                // Получаем или создаем данные для этого дня
                DayForecastData dayData = dailyData.get(forecastDate);
                if (dayData == null) {
                    dayData = new DayForecastData();
                    dayData.date = forecastDate;
                    dailyData.put(forecastDate, dayData);
                }

                // Добавляем прогноз
                dayData.addForecast(forecastItem, forecastDateTime);
            }

            // Получаем отсортированный список дней
            List<LocalDate> sortedDates = new ArrayList<>(dailyData.keySet());
            Collections.sort(sortedDates);

            // Сегодняшняя дата
            LocalDate today = LocalDate.now(UTC_ZONE);

            // Создаем прогнозы на следующие 4 дня (исключая сегодня)
            int count = 0;
            for (LocalDate date : sortedDates) {
                // Пропускаем сегодняшний день
                if (date.isBefore(today) || date.equals(today)) {
                    continue;
                }

                DayForecastData dayData = dailyData.get(date);
                Forecast forecast = createDailyForecast(dayData);
                if (forecast != null) {
                    forecasts.add(forecast);
                    count++;

                    if (count >= 4) {
                        break;
                    }
                }
            }

            System.out.println("Создано " + forecasts.size() + " дневных прогнозов");
            return forecasts;

        } catch (Exception e) {
            System.err.println("Ошибка парсинга прогноза: " + e.getMessage());
            System.err.println("JSON (первые 500 символов): " +
                    (json != null ? json.substring(0, Math.min(500, json.length())) : "null"));
            e.printStackTrace();
            return new ArrayList<>();
        }
    }

    /**
     * Создать дневной прогноз из данных за день
     */
    private static Forecast createDailyForecast(DayForecastData dayData) {
        if (dayData == null || dayData.forecasts.isEmpty()) {
            return null;
        }

        try {
            Forecast forecast = new Forecast();
            forecast.setDate(dayData.date);

            // Устанавливаем температуры
            forecast.setTempDay(dayData.maxTemp);
            forecast.setTempNight(dayData.minTemp);
            forecast.setTempMin(dayData.absoluteMinTemp);
            forecast.setTempMax(dayData.absoluteMaxTemp);

            // Среднее давление и влажность
            if (dayData.forecastCount > 0) {
                forecast.setPressure(dayData.pressureSum / dayData.forecastCount);
                forecast.setHumidity((int) (dayData.humiditySum / dayData.forecastCount));
                forecast.setWindSpeed(dayData.windSpeedSum / dayData.forecastCount);
            }

            // Выбираем прогноз на полдень (12:00-15:00) для описания
            JsonObject selectedForecast = dayData.getMiddayForecast();
            if (selectedForecast == null) {
                selectedForecast = dayData.forecasts.get(0);
            }

            // Погодные условия
            JsonArray weatherArray = selectedForecast.getAsJsonArray("weather");
            JsonObject weather = weatherArray.get(0).getAsJsonObject();
            forecast.setDescription(weather.get("description").getAsString());
            forecast.setIconCode(weather.get("icon").getAsString());

            // Ветер из выбранного прогноза
            JsonObject wind = selectedForecast.getAsJsonObject("wind");
            if (wind.has("deg")) {
                forecast.setWindDirection(getWindDirection(wind.get("deg").getAsDouble()));
            }

            // Вероятность осадков (максимальная за день)
            forecast.setPop(dayData.maxPop);

            // Суммарные осадки за день
            forecast.setPrecipitation(dayData.totalPrecipitation);

            return forecast;

        } catch (Exception e) {
            System.err.println("Ошибка создания дневного прогноза: " + e.getMessage());
            return null;
        }
    }

    /**
     * Вспомогательный класс для хранения данных за день
     */
    private static class DayForecastData {
        LocalDate date;
        List<JsonObject> forecasts = new ArrayList<>();

        double maxTemp = Double.MIN_VALUE;
        double minTemp = Double.MAX_VALUE;
        double absoluteMinTemp = Double.MAX_VALUE;
        double absoluteMaxTemp = Double.MIN_VALUE;
        double pressureSum = 0;
        double humiditySum = 0;
        double windSpeedSum = 0;
        double maxPop = 0;
        double totalPrecipitation = 0;
        int forecastCount = 0;

        void addForecast(JsonObject forecast, LocalDateTime dateTime) {
            forecasts.add(forecast);

            try {
                JsonObject main = forecast.getAsJsonObject("main");

                double temp = main.get("temp").getAsDouble();
                double tempMin = main.get("temp_min").getAsDouble();
                double tempMax = main.get("temp_max").getAsDouble();

                // Обновляем температуры
                maxTemp = Math.max(maxTemp, temp);
                minTemp = Math.min(minTemp, temp);
                absoluteMinTemp = Math.min(absoluteMinTemp, tempMin);
                absoluteMaxTemp = Math.max(absoluteMaxTemp, tempMax);

                // Суммируем для средних
                pressureSum += main.get("pressure").getAsDouble();
                humiditySum += main.get("humidity").getAsInt();

                JsonObject wind = forecast.getAsJsonObject("wind");
                windSpeedSum += wind.get("speed").getAsDouble();

                // Вероятность осадков
                if (forecast.has("pop")) {
                    double pop = forecast.get("pop").getAsDouble();
                    maxPop = Math.max(maxPop, pop);
                }

                // Осадки
                if (forecast.has("rain")) {
                    JsonObject rain = forecast.getAsJsonObject("rain");
                    if (rain.has("3h")) {
                        totalPrecipitation += rain.get("3h").getAsDouble();
                    }
                }
                if (forecast.has("snow")) {
                    JsonObject snow = forecast.getAsJsonObject("snow");
                    if (snow.has("3h")) {
                        totalPrecipitation += snow.get("3h").getAsDouble();
                    }
                }

                forecastCount++;

            } catch (Exception e) {
                System.err.println("Ошибка обработки прогноза: " + e.getMessage());
            }
        }

        JsonObject getMiddayForecast() {
            for (JsonObject forecast : forecasts) {
                try {
                    long dt = forecast.get("dt").getAsLong();
                    LocalDateTime dateTime = LocalDateTime.ofInstant(
                            Instant.ofEpochSecond(dt), UTC_ZONE
                    );
                    int hour = dateTime.getHour();

                    // Прогноз на полдень (12:00-15:00)
                    if (hour >= 12 && hour <= 15) {
                        return forecast;
                    }
                } catch (Exception e) {
                    continue;
                }
            }
            return null;
        }
    }

    /**
     * Парсинг списка городов для автодополнения
     */
    public static List<City> parseCityList(String json) {
        System.out.println("Парсинг списка городов из JSON");
        List<City> cities = new ArrayList<>();

        try {
            if (json == null || json.isEmpty() || json.equals("[]")) {
                System.out.println("Пустой ответ при поиске городов");
                return cities;
            }

            JsonArray cityArray = gson.fromJson(json, JsonArray.class);
            System.out.println("Найден массив из " + cityArray.size() + " элементов");

            for (JsonElement element : cityArray) {
                try {
                    JsonObject cityObj = element.getAsJsonObject();
                    City city = new City();

                    // Имя города
                    if (cityObj.has("name")) {
                        city.setName(cityObj.get("name").getAsString());
                    } else {
                        continue;
                    }

                    // Страна
                    if (cityObj.has("country")) {
                        String country = cityObj.get("country").getAsString();
                        city.setCountry(country);

                        if (country.length() >= 2) {
                            city.setCountryCode(country.substring(0, 2).toUpperCase());
                        } else {
                            city.setCountryCode(country.toUpperCase());
                        }
                    }

                    // Штат/регион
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

                    cities.add(city);

                } catch (Exception e) {
                    System.err.println("Ошибка парсинга города: " + e.getMessage());
                }
            }

            System.out.println("Успешно распарсено " + cities.size() + " городов");
            return cities;

        } catch (Exception e) {
            System.err.println("Ошибка парсинга списка городов: " + e.getMessage());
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