package org.example.weatherapp.model;

import java.time.LocalDate;

/**
 * Модель прогноза погоды на день
 */
public class Forecast {
    private LocalDate date;
    private double tempDay;
    private double tempNight;
    private double tempEve;
    private double tempMorn;
    private int humidity;
    private double pressure;
    private String description;
    private String iconCode;

    // Конструкторы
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

    public double getTempEve() { return tempEve; }
    public void setTempEve(double tempEve) { this.tempEve = tempEve; }

    public double getTempMorn() { return tempMorn; }
    public void setTempMorn(double tempMorn) { this.tempMorn = tempMorn; }

    public int getHumidity() { return humidity; }
    public void setHumidity(int humidity) { this.humidity = humidity; }

    public double getPressure() { return pressure; }
    public void setPressure(double pressure) { this.pressure = pressure; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getIconCode() { return iconCode; }
    public void setIconCode(String iconCode) { this.iconCode = iconCode; }

    public String getDayOfWeek() {
        String[] days = {"ВС", "ПН", "ВТ", "СР", "ЧТ", "ПТ", "СБ"};
        return days[date.getDayOfWeek().getValue() % 7];
    }
}