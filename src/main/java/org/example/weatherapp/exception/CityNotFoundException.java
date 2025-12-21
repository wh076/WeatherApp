package org.example.weatherapp.exception;

/**
 * Исключение для случая, когда город не найден
 */
public class CityNotFoundException extends RuntimeException {

    public CityNotFoundException() {
        super();
    }

    public CityNotFoundException(String message) {
        super(message);
    }

    public CityNotFoundException(String message, Throwable cause) {
        super(message, cause);
    }

    public CityNotFoundException(Throwable cause) {
        super(cause);
    }
}