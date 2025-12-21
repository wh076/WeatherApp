package org.example.weatherapp.model;

public class City {
    private int id;
    private String name;
    private String country;
    private String countryCode;
    private String state;
    private double latitude;
    private double longitude;

    // Конструктор по умолчанию
    public City() {}

    // Конструктор для быстрого создания
    public City(String name, String countryCode, double latitude, double longitude) {
        this.name = name;
        this.countryCode = countryCode;
        this.latitude = latitude;
        this.longitude = longitude;
    }

    // Конструктор с state
    public City(String name, String countryCode, String state,
                double latitude, double longitude) {
        this.name = name;
        this.countryCode = countryCode;
        this.state = state;
        this.latitude = latitude;
        this.longitude = longitude;
    }

    // Полный конструктор
    public City(String name, String country, String countryCode, String state,
                double latitude, double longitude) {
        this.name = name;
        this.country = country;
        this.countryCode = countryCode;
        this.state = state;
        this.latitude = latitude;
        this.longitude = longitude;
    }

    // Геттеры и сеттеры
    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getCountry() {
        return country;
    }

    public void setCountry(String country) {
        this.country = country;
    }

    public String getCountryCode() {
        return countryCode;
    }

    public void setCountryCode(String countryCode) {
        this.countryCode = countryCode;
    }

    public String getState() {
        return state;
    }

    public void setState(String state) {
        this.state = state;
    }

    public double getLatitude() {
        return latitude;
    }

    public void setLatitude(double latitude) {
        this.latitude = latitude;
    }

    public double getLongitude() {
        return longitude;
    }

    public void setLongitude(double longitude) {
        this.longitude = longitude;
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        sb.append("City{");
        sb.append("id=").append(id);
        sb.append(", name='").append(name).append('\'');
        if (country != null) {
            sb.append(", country='").append(country).append('\'');
        }
        if (countryCode != null) {
            sb.append(", countryCode='").append(countryCode).append('\'');
        }
        if (state != null) {
            sb.append(", state='").append(state).append('\'');
        }
        sb.append(", latitude=").append(latitude);
        sb.append(", longitude=").append(longitude);
        sb.append('}');
        return sb.toString();
    }
}