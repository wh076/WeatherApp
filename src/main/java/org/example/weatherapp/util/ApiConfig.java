package org.example.weatherapp.util;

public class ApiConfig {
    public static final String API_KEY = ConfigLoader.getOpenWeatherApiKey();
    public static final String BASE_URL = "https://api.openweathermap.org";
    public static final String CURRENT_WEATHER_URL = BASE_URL + "/data/2.5/weather";
    public static final String FORECAST_URL = BASE_URL + "/data/2.5/forecast";
    public static final String GEOCODING_URL = BASE_URL + "/geo/1.0/direct";
    public static final String UNITS_METRIC = "metric";
    public static final String LANGUAGE_RU = "ru";
    public static final int CACHE_DURATION_MINUTES = 10;
    public static final int MAX_AUTOCOMPLETE_RESULTS = 5;
    public static final int FORECAST_DAYS = 4;

    public static boolean isApiKeyValid() {
        return API_KEY != null && !API_KEY.trim().isEmpty() && !API_KEY.equals("your_api_key_here");
    }

    public static String getCurrentWeatherUrl(double lat, double lon, String units, String lang) {
        return String.format("%s?lat=%.4f&lon=%.4f&appid=%s&units=%s&lang=%s",
                CURRENT_WEATHER_URL, lat, lon, API_KEY, units, lang);
    }

    public static String getGeocodingUrl(String cityName, int limit) {
        return String.format("%s?q=%s&limit=%d&appid=%s",
                GEOCODING_URL, cityName, limit, API_KEY);
    }
}