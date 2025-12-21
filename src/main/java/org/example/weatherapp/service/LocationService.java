package org.example.weatherapp.service;

import org.example.weatherapp.model.City;
import org.example.weatherapp.util.ApiClient;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;

public class LocationService {
    private final ApiClient apiClient;

    public LocationService() {
        this.apiClient = new ApiClient();
    }

    /**
     * Определить город по IP адресу (используем бесплатный API)
     */
    public City getCityByIP() {
        try {
            System.out.println("Определение местоположения по IP...");

            // Используем ipapi.co - бесплатный сервис геолокации
            String url = "https://ipapi.co/json/";

            HttpURLConnection connection = (HttpURLConnection) new URL(url).openConnection();
            connection.setRequestMethod("GET");
            connection.setRequestProperty("User-Agent", "WeatherApp/1.0");
            connection.setConnectTimeout(5000);
            connection.setReadTimeout(5000);

            int responseCode = connection.getResponseCode();

            if (responseCode == 200) {
                BufferedReader reader = new BufferedReader(
                        new InputStreamReader(connection.getInputStream(), "UTF-8"));

                StringBuilder response = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) {
                    response.append(line);
                }
                reader.close();

                // Парсим ответ
                return parseIPLocationResponse(response.toString());

            } else {
                System.err.println("Ошибка при определении местоположения: код " + responseCode);
            }

        } catch (Exception e) {
            System.err.println("Не удалось определить местоположение по IP: " + e.getMessage());
        }

        return null;
    }

    /**
     * Парсинг ответа от ipapi.co
     */
    private City parseIPLocationResponse(String json) {
        try {
            // Используем простой парсинг (можно заменить на Gson если нужно)
            String cityName = extractJsonField(json, "city");
            String countryCode = extractJsonField(json, "country_code");
            String countryName = extractJsonField(json, "country_name");
            String latitudeStr = extractJsonField(json, "latitude");
            String longitudeStr = extractJsonField(json, "longitude");

            if (cityName != null && !cityName.isEmpty() &&
                    countryCode != null && !countryCode.isEmpty()) {

                double latitude = 0.0;
                double longitude = 0.0;

                try {
                    latitude = Double.parseDouble(latitudeStr);
                    longitude = Double.parseDouble(longitudeStr);
                } catch (NumberFormatException e) {
                    // Если не удалось получить координаты, используем дефолтные
                    System.err.println("Не удалось распарсить координаты, используем город по умолчанию");
                }

                City city = new City();
                city.setName(cityName);
                city.setCountry(countryName);
                city.setCountryCode(countryCode.toUpperCase());
                city.setLatitude(latitude);
                city.setLongitude(longitude);

                System.out.println("Определен город по IP: " + cityName + ", " + countryCode);
                return city;
            }

        } catch (Exception e) {
            System.err.println("Ошибка парсинга ответа геолокации: " + e.getMessage());
        }

        return null;
    }

    /**
     * Простой парсинг JSON поля
     */
    private String extractJsonField(String json, String fieldName) {
        try {
            String searchPattern = "\"" + fieldName + "\":";
            int startIndex = json.indexOf(searchPattern);

            if (startIndex != -1) {
                startIndex += searchPattern.length();
                int endIndex = json.indexOf(",", startIndex);
                if (endIndex == -1) {
                    endIndex = json.indexOf("}", startIndex);
                }

                if (endIndex != -1) {
                    String value = json.substring(startIndex, endIndex).trim();

                    // Убираем кавычки если они есть
                    if (value.startsWith("\"") && value.endsWith("\"")) {
                        value = value.substring(1, value.length() - 1);
                    }

                    return value;
                }
            }
        } catch (Exception e) {
            // Просто возвращаем null при ошибке
        }

        return null;
    }

    /**
     * Получить погоду для текущего местоположения
     */
    public City getCurrentLocationCity() {
        try {
            // Сначала пробуем определить по IP
            City ipCity = getCityByIP();

            if (ipCity != null && ipCity.getLatitude() != 0.0 && ipCity.getLongitude() != 0.0) {
                return ipCity;
            }

            // Если по IP не получилось, используем fallback
            return getFallbackCity();

        } catch (Exception e) {
            System.err.println("Ошибка при определении местоположения: " + e.getMessage());
            return getFallbackCity();
        }
    }

    /**
     * Город по умолчанию, если не удалось определить местоположение
     */
    private City getFallbackCity() {
        // Можно брать из настроек или использовать популярные города
        System.out.println("Используем город по умолчанию: Москва");
        return new City("Москва", "Россия", "RU", 55.7558, 37.6173);
    }
}