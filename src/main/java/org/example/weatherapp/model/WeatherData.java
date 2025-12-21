package org.example.weatherapp.model;

import java.time.LocalDateTime;

/**
 * Модель текущей погоды
 */
public class WeatherData {
    private City city;
    private double temperature;
    private double feelsLike;
    private double tempMin;
    private double tempMax;
    private int humidity;
    private double pressure;
    private double windSpeed;
    private String windDirection;
    private String description;
    private String iconCode;
    private LocalDateTime timestamp;
    private int visibility; // км
    private int cloudiness; // %
    private String sunrise; // время восхода
    private String sunset;  // время заката

    public WeatherData() {}

    // Геттеры и сеттеры для существующих полей...

    // Дополняем геттеры и сеттеры:
    public int getVisibility() { return visibility; }
    public void setVisibility(int visibility) { this.visibility = visibility; }

    public int getCloudiness() { return cloudiness; }
    public void setCloudiness(int cloudiness) { this.cloudiness = cloudiness; }

    public String getSunrise() { return sunrise; }
    public void setSunrise(String sunrise) { this.sunrise = sunrise; }

    public String getSunset() { return sunset; }
    public void setSunset(String sunset) { this.sunset = sunset; }

    /**
     * Получить URL иконки погоды
     */
    public String getIconUrl() {
        if (iconCode != null && !iconCode.isEmpty()) {
            return "https://openweathermap.org/img/wn/" + iconCode + "@2x.png";
        }
        return null;
    }

    /**
     * Получить температуру в отформатированном виде
     */
    public String getFormattedTemperature() {
        return String.format("%.1f°C", temperature);
    }

    /**
     * Получить ощущаемую температуру
     */
    public String getFormattedFeelsLike() {
        return String.format("%.1f°C", feelsLike);
    }

    /**
     * Получить диапазон температур
     */
    public String getTemperatureRange() {
        return String.format("%.1f°C / %.1f°C", tempMin, tempMax);
    }

    /**
     * Получить форматированную скорость ветра
     */
    public String getFormattedWindSpeed() {
        return String.format("%.1f м/с", windSpeed);
    }

    /**
     * Получить форматированное давление
     */
    public String getFormattedPressure() {
        return String.format("%.0f гПа", pressure);
    }

    // Существующие геттеры и сеттеры (уже были в твоем коде)
    public City getCity() { return city; }
    public void setCity(City city) { this.city = city; }

    public double getTemperature() { return temperature; }
    public void setTemperature(double temperature) { this.temperature = temperature; }

    public double getFeelsLike() { return feelsLike; }
    public void setFeelsLike(double feelsLike) { this.feelsLike = feelsLike; }

    public double getTempMin() { return tempMin; }
    public void setTempMin(double tempMin) { this.tempMin = tempMin; }

    public double getTempMax() { return tempMax; }
    public void setTempMax(double tempMax) { this.tempMax = tempMax; }

    public int getHumidity() { return humidity; }
    public void setHumidity(int humidity) { this.humidity = humidity; }

    public double getPressure() { return pressure; }
    public void setPressure(double pressure) { this.pressure = pressure; }

    public double getWindSpeed() { return windSpeed; }
    public void setWindSpeed(double windSpeed) { this.windSpeed = windSpeed; }

    public String getWindDirection() { return windDirection; }
    public void setWindDirection(String windDirection) { this.windDirection = windDirection; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getIconCode() { return iconCode; }
    public void setIconCode(String iconCode) { this.iconCode = iconCode; }

    public LocalDateTime getTimestamp() { return timestamp; }
    public void setTimestamp(LocalDateTime timestamp) { this.timestamp = timestamp; }

    @Override
    public String toString() {
        return String.format("Погода в %s: %.1f°C, %s (ощущается как %.1f°C)",
                city != null ? city.getName() : "Unknown",
                temperature,
                description != null ? description : "Unknown",
                feelsLike);
    }
}