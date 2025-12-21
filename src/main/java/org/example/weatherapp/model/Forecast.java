package org.example.weatherapp.model;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * Модель прогноза погоды на день
 */
public class Forecast {
    private LocalDate date;
    private double tempDay;
    private double tempNight;
    private double tempMin;
    private double tempMax;
    private int humidity;
    private double pressure;
    private double windSpeed;
    private String windDirection;
    private String description;
    private String iconCode;
    private double pop; // probability of precipitation (0-1)
    private double precipitation; // мм осадков

    private static final DateTimeFormatter DATE_FORMATTER =
            DateTimeFormatter.ofPattern("dd.MM", Locale.getDefault());

    public Forecast() {}

    public Forecast(LocalDate date, String description, String iconCode) {
        this.date = date;
        this.description = description;
        this.iconCode = iconCode;
    }

    // Геттеры и сеттеры
    public LocalDate getDate() { return date; }
    public void setDate(LocalDate date) { this.date = date; }

    public double getTempDay() { return tempDay; }
    public void setTempDay(double tempDay) { this.tempDay = tempDay; }

    public double getTempNight() { return tempNight; }
    public void setTempNight(double tempNight) { this.tempNight = tempNight; }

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

    public double getPop() { return pop; }
    public void setPop(double pop) { this.pop = pop; }

    public double getPrecipitation() { return precipitation; }
    public void setPrecipitation(double precipitation) { this.precipitation = precipitation; }

    // Методы для UI

    public String getFormattedDate() {
        return date.format(DATE_FORMATTER); // "21.12"
    }

    public String getDayOfWeek() {
        String[] days = {"ВС", "ПН", "ВТ", "СР", "ЧТ", "ПТ", "СБ"};
        return days[date.getDayOfWeek().getValue() % 7];
    }

    public String getFormattedTempDay() {
        return String.format("%.0f°C", tempDay);
    }

    public String getFormattedTempNight() {
        return String.format("%.0f°C", tempNight);
    }

    public String getFormattedTempRange() {
        return String.format("%.0f°C / %.0f°C", tempMin, tempMax);
    }

    public String getFormattedPrecipitation() {
        if (precipitation > 0) {
            return String.format("%.1f мм", precipitation);
        }
        return "—";
    }

    public String getFormattedPop() {
        if (pop > 0) {
            return String.format("%.0f%%", pop * 100);
        }
        return "—";
    }

    public String getFormattedWindSpeed() {
        return String.format("%.1f м/с", windSpeed);
    }

    public String getIconUrl() {
        if (iconCode != null && !iconCode.isEmpty()) {
            return "https://openweathermap.org/img/wn/" + iconCode + "@2x.png";
        }
        return null;
    }

    @Override
    public String toString() {
        return String.format("%s: %.0f°C, %s",
                getDayOfWeek(), tempDay, description);
    }
}