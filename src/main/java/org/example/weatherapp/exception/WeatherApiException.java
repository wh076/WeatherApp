package org.example.weatherapp.exception;

/**
 * Исключение для ошибок API погоды
 */
public class WeatherApiException extends RuntimeException {

    public WeatherApiException() {
        super();
    }

    public WeatherApiException(String message) {
        super(message);
    }

    public WeatherApiException(String message, Throwable cause) {
        super(message, cause);
    }

    public WeatherApiException(Throwable cause) {
        super(cause);
    }
}