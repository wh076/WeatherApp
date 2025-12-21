package org.example.weatherapp.model;

/**
 * Модель города
 */
public class City {
    private int id;
    private String name;
    private String country;
    private String countryCode;
    private double latitude;
    private double longitude;

    // Конструкторы
    public City() {}

    public City(String name, String country, String countryCode, double latitude, double longitude) {
        this.name = name;
        this.country = country;
        this.countryCode = countryCode;
        this.latitude = latitude;
        this.longitude = longitude;
    }

    // Геттеры и сеттеры
    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getCountry() { return country; }
    public void setCountry(String country) { this.country = country; }

    public String getCountryCode() { return countryCode; }
    public void setCountryCode(String countryCode) { this.countryCode = countryCode; }

    public double getLatitude() { return latitude; }
    public void setLatitude(double latitude) { this.latitude = latitude; }

    public double getLongitude() { return longitude; }
    public void setLongitude(double longitude) { this.longitude = longitude; }

    @Override
    public String toString() {
        return String.format("%s, %s", name, country);
    }
}