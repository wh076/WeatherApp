package org.example.weatherapp.controller;

import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;
import org.example.weatherapp.model.City;
import org.example.weatherapp.model.WeatherData;
import org.example.weatherapp.service.LocationService;
import org.example.weatherapp.service.WeatherService;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class MainController {

    @FXML private TextField searchField;
    @FXML private Button searchButton;
    @FXML private Label cityNameLabel;
    @FXML private Label temperatureLabel;
    @FXML private Label descriptionLabel;
    @FXML private Label feelsLikeLabel;
    @FXML private Label humidityLabel;
    @FXML private Label pressureLabel;
    @FXML private Label windLabel;
    @FXML private Label visibilityLabel;
    @FXML private Label sunriseLabel;
    @FXML private Label sunsetLabel;
    @FXML private Label forecastTitle;

    @FXML private VBox weatherInfoBox;
    @FXML private VBox loadingBox;
    @FXML private ListView<String> suggestionsList;
    @FXML private VBox forecastContainer;

    private WeatherService weatherService;
    private LocationService locationService;
    private final ObservableList<String> suggestions = FXCollections.observableArrayList();

    @FXML
    public void initialize() {
        System.out.println("Инициализация MainController");

        try {
            // Инициализация сервисов
            weatherService = new WeatherService();
            locationService = new LocationService();

            // Проверяем соединение с API
            boolean connected = weatherService.testConnection();
            if (!connected) {
                showAlert("Предупреждение",
                        "Не удалось подключиться к API OpenWeatherMap.\n" +
                                "Проверьте:\n" +
                                "1. Подключение к интернету\n" +
                                "2. API ключ в ApiConfig.java\n" +
                                "Приложение может работать некорректно.");
            }

            // Настройка списка предложений
            suggestionsList.setItems(suggestions);
            setupSuggestions();

            // Показываем начальное состояние
            showLoading(false);
            weatherInfoBox.setVisible(false);
            suggestionsList.setVisible(false);
            forecastTitle.setVisible(false);

            // Фокус на поле поиска
            Platform.runLater(() -> searchField.requestFocus());

            System.out.println("MainController инициализирован успешно");

            // Автоматически определяем местоположение и показываем погоду
            Platform.runLater(this::loadWeatherForCurrentLocation);

        } catch (Exception e) {
            System.err.println("Ошибка при инициализации контроллера: " + e.getMessage());
            e.printStackTrace();
            showAlert("Критическая ошибка",
                    "Не удалось инициализировать приложение:\n" + e.getMessage());
        }
    }

    /**
     * Настройка системы автодополнения
     */
    private void setupSuggestions() {
        // Реакция на ввод текста
        searchField.textProperty().addListener((observable, oldValue, newValue) -> {
            if (newValue.length() >= 2) {
                searchSuggestions(newValue);
            } else {
                suggestions.clear();
                suggestionsList.setVisible(false);
            }
        });

        // Обработка выбора из списка
        suggestionsList.setOnMouseClicked(event -> {
            String selected = suggestionsList.getSelectionModel().getSelectedItem();
            if (selected != null) {
                searchField.setText(selected);
                suggestionsList.setVisible(false);
                searchWeather();
            }
        });

        // Обработка клавиши Enter в поле поиска
        searchField.setOnAction(event -> searchWeather());
    }

    /**
     * Поиск подсказок для автодополнения
     */
    private void searchSuggestions(String query) {
        new Thread(() -> {
            try {
                List<City> cities = weatherService.searchCities(query);

                Platform.runLater(() -> {
                    suggestions.clear();

                    if (!cities.isEmpty()) {
                        List<String> cityNames = new ArrayList<>();
                        int limit = Math.min(5, cities.size());
                        for (int i = 0; i < limit; i++) {
                            City city = cities.get(i);
                            if (city.getCountryCode() != null && !city.getCountryCode().isEmpty()) {
                                cityNames.add(String.format("%s, %s", city.getName(), city.getCountryCode()));
                            } else {
                                cityNames.add(city.getName());
                            }
                        }

                        suggestions.addAll(cityNames);
                        suggestionsList.setVisible(true);

                        // Автоматически выбираем первый элемент
                        if (!suggestions.isEmpty()) {
                            suggestionsList.getSelectionModel().selectFirst();
                        }
                    } else {
                        suggestionsList.setVisible(false);
                    }
                });

            } catch (Exception e) {
                System.err.println("Ошибка при поиске предложений: " + e.getMessage());
            }
        }).start();
    }

    /**
     * Загрузить погоду для текущего местоположения пользователя
     */
    private void loadWeatherForCurrentLocation() {
        System.out.println("Определение местоположения пользователя...");

        // Показываем загрузку
        showLoading(true);
        weatherInfoBox.setVisible(false);
        forecastTitle.setVisible(false);

        new Thread(() -> {
            try {
                // Определяем город по IP
                City currentCity = locationService.getCurrentLocationCity();

                if (currentCity != null) {
                    final String cityName = currentCity.getName();
                    final String countryCode = currentCity.getCountryCode();

                    System.out.println("Определен город: " + cityName + ", " + countryCode);

                    // Устанавливаем в поле поиска
                    Platform.runLater(() -> {
                        if (countryCode != null && !countryCode.isEmpty()) {
                            searchField.setText(cityName + ", " + countryCode);
                        } else {
                            searchField.setText(cityName);
                        }
                    });

                    // Получаем погоду для этого города
                    Optional<WeatherData> weatherData = weatherService.getWeatherForCity(cityName, countryCode);

                    Platform.runLater(() -> {
                        showLoading(false);

                        if (weatherData.isPresent()) {
                            updateWeatherDisplay(weatherData.get());
                            weatherInfoBox.setVisible(true);
                            System.out.println("Погода успешно загружена для местоположения: " + cityName);
                        } else {
                            // Если не удалось получить погоду для текущего города,
                            // показываем приветственное сообщение
                            weatherInfoBox.setVisible(false);
                            System.out.println("Не удалось получить погоду для местоположения: " + cityName);
                            showWelcomeMessage();
                        }
                    });
                } else {
                    Platform.runLater(() -> {
                        showLoading(false);
                        showWelcomeMessage();
                    });
                }

            } catch (Exception e) {
                System.err.println("Ошибка при определении местоположения: " + e.getMessage());
                Platform.runLater(() -> {
                    showLoading(false);
                    showWelcomeMessage();
                });
            }
        }).start();
    }

    @FXML
    private void searchWeather() {
        final String query = searchField.getText().trim();
        if (query.isEmpty()) {
            showAlert("Ошибка", "Введите название города");
            return;
        }

        // Скрываем предложения
        suggestionsList.setVisible(false);
        suggestions.clear();

        // Показываем загрузку
        showLoading(true);
        weatherInfoBox.setVisible(false);
        forecastTitle.setVisible(false);

        System.out.println("Начинаем поиск погоды для: '" + query + "'");

        new Thread(() -> {
            try {
                // Парсим строку запроса
                String cityName = query;
                String countryCode = null;

                if (query.contains(",")) {
                    String[] parts = query.split(",", 2);
                    cityName = parts[0].trim();
                    if (parts.length > 1) {
                        countryCode = parts[1].trim().toUpperCase();
                        System.out.println("Извлечен код страны: '" + countryCode + "'");
                    }
                }

                final String finalCityName = cityName;
                final String finalCountryCode = countryCode;

                System.out.println("Поиск погоды для: '" + finalCityName + "', страна: '" + finalCountryCode + "'");

                Optional<WeatherData> weatherData = weatherService.getWeatherForCity(finalCityName, finalCountryCode);

                Platform.runLater(() -> {
                    showLoading(false);

                    if (weatherData.isPresent()) {
                        updateWeatherDisplay(weatherData.get());
                        weatherInfoBox.setVisible(true);
                        System.out.println("Погода успешно отображена для '" + finalCityName + "'");
                    } else {
                        System.err.println("Не удалось получить погоду для: '" + query + "'");
                        showAlert("Ошибка",
                                String.format("Не удалось получить погоду для: %s\n\n" +
                                        "Проверьте:\n" +
                                        "1. Правильность написания города\n" +
                                        "2. Указание страны при необходимости (например, 'London, GB')\n" +
                                        "3. Подключение к интернету\n" +
                                        "4. API ключ в файле ApiConfig.java", query));
                    }
                });

            } catch (Exception e) {
                System.err.println("Критическая ошибка при поиске погоды: " + e.getMessage());
                e.printStackTrace();
                Platform.runLater(() -> {
                    showLoading(false);
                    showAlert("Критическая ошибка",
                            String.format("Произошла ошибка: %s\n\n" +
                                    "Проверьте консоль для подробностей.", e.getMessage()));
                });
            }
        }).start();
    }

    /**
     * Обновить отображение данных о погоде
     */
    private void updateWeatherDisplay(WeatherData weatherData) {
        try {
            // Обновляем основные поля
            String cityDisplay = weatherData.getCity().getName();
            if (weatherData.getCity().getCountryCode() != null &&
                    !weatherData.getCity().getCountryCode().isEmpty() &&
                    !weatherData.getCity().getCountryCode().equals("Unknown")) {
                cityDisplay += ", " + weatherData.getCity().getCountryCode();
            }

            cityNameLabel.setText(cityDisplay);
            temperatureLabel.setText(String.format("%.1f°C", weatherData.getTemperature()));
            descriptionLabel.setText(capitalizeFirstLetter(weatherData.getDescription()));

            // Обновляем детали
            feelsLikeLabel.setText(String.format("%.1f°C", weatherData.getFeelsLike()));
            humidityLabel.setText(String.format("%d%%", weatherData.getHumidity()));
            pressureLabel.setText(String.format("%.0f hPa", weatherData.getPressure()));
            windLabel.setText(String.format("%.1f м/с, %s",
                    weatherData.getWindSpeed(),
                    weatherData.getWindDirection() != null ? weatherData.getWindDirection() : ""));

            if (weatherData.getVisibility() > 0) {
                visibilityLabel.setText(String.format("%.1f км", weatherData.getVisibility()));
            } else {
                visibilityLabel.setText("Нет данных");
            }

            sunriseLabel.setText(weatherData.getSunrise() != null ? weatherData.getSunrise() : "--:--");
            sunsetLabel.setText(weatherData.getSunset() != null ? weatherData.getSunset() : "--:--");

            // Показываем заголовок прогноза
            forecastTitle.setVisible(true);
            forecastTitle.setText("Прогноз для " + weatherData.getCity().getName());

        } catch (Exception e) {
            System.err.println("Ошибка при обновлении отображения погоды: " + e.getMessage());
            e.printStackTrace();
        }
    }

    /**
     * Показать приветственное сообщение
     */
    private void showWelcomeMessage() {
        // Можно показать приветственное сообщение или подсказки
        System.out.println("Показываем приветственное сообщение");

        // Очищаем поле поиска
        searchField.clear();
        searchField.setPromptText("Введите город (например: Москва или London, GB)");

        // Показываем подсказку
        showAlert("Добро пожаловать!",
                "Добро пожаловать в Weather App!\n\n" +
                        "Введите название города в поле поиска.\n" +
                        "Для более точного поиска укажите код страны:\n" +
                        "• Москва или London\n" +
                        "• London, GB (Великобритания)\n" +
                        "• New York, US (США)\n" +
                        "• Paris, FR (Франция)\n\n" +
                        "Приложение попытается определить ваш город автоматически.");
    }

    /**
     * Показать/скрыть индикатор загрузки
     */
    private void showLoading(boolean show) {
        loadingBox.setVisible(show);
        searchButton.setDisable(show);
    }

    /**
     * Сделать первую букву заглавной
     */
    private String capitalizeFirstLetter(String text) {
        if (text == null || text.isEmpty()) {
            return text;
        }
        return text.substring(0, 1).toUpperCase() + text.substring(1);
    }

    /**
     * Показать информационное окно
     */
    private void showAlert(String title, String message) {
        Platform.runLater(() -> {
            Alert alert = new Alert(Alert.AlertType.INFORMATION);
            alert.setTitle(title);
            alert.setHeaderText(null);
            alert.setContentText(message);
            alert.showAndWait();
        });
    }

    @FXML
    private void onRefresh() {
        System.out.println("Обновление погоды");
        searchWeather();
    }

    @FXML
    private void onClear() {
        searchField.clear();
        suggestionsList.setVisible(false);
        suggestions.clear();
        searchField.requestFocus();
    }
}