package org.example.weatherapp.controller;

import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.*;
import org.example.weatherapp.exception.CityNotFoundException;
import org.example.weatherapp.exception.WeatherApiException;
import org.example.weatherapp.model.City;
import org.example.weatherapp.model.Forecast;
import org.example.weatherapp.model.WeatherData;
import org.example.weatherapp.service.LocationService;
import org.example.weatherapp.service.WeatherService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class MainController {

    private static final Logger userLogger = LoggerFactory.getLogger("USER");
    private static final Logger logger = LoggerFactory.getLogger(MainController.class);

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
        logger.info("Инициализация MainController");
        try {
            weatherService = new WeatherService();
            locationService = new LocationService();

            // Проверка соединения с API
            boolean connected = weatherService.testConnection();
            if (!connected) {
                userLogger.warn("Нет подключения к OpenWeatherMap API");
                showAlert("Предупреждение",
                        "Не удалось подключиться к API OpenWeatherMap.\n" +
                                "Проверьте:\n" +
                                "1. Подключение к интернету\n" +
                                "2. API ключ в ApiConfig.java\n" +
                                "Приложение может работать в офлайн-режиме.");
            }

            suggestionsList.setItems(suggestions);
            setupSuggestions();

            showLoading(false);
            weatherInfoBox.setVisible(false);
            suggestionsList.setVisible(false);
            forecastTitle.setVisible(false);
            forecastContainer.getChildren().clear();

            Platform.runLater(() -> searchField.requestFocus());
            Platform.runLater(this::loadWeatherForCurrentLocation);

            logger.info("MainController инициализирован успешно");
        } catch (Exception e) {
            logger.error("Ошибка при инициализации MainController", e);
            showAlert("Критическая ошибка", "Не удалось инициализировать приложение:\n" + e.getMessage());
        }
    }

    private void setupSuggestions() {
        searchField.textProperty().addListener((observable, oldValue, newValue) -> {
            if (newValue != null && newValue.length() >= 2) {
                searchSuggestions(newValue);
            } else {
                suggestions.clear();
                suggestionsList.setVisible(false);
            }
        });

        suggestionsList.setOnMouseClicked(event -> {
            String selected = suggestionsList.getSelectionModel().getSelectedItem();
            if (selected != null) {
                searchField.setText(selected);
                suggestionsList.setVisible(false);
                searchWeather();
            }
        });

        searchField.setOnAction(event -> searchWeather());
    }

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
                            String display = city.getCountryCode() != null && !city.getCountryCode().isEmpty()
                                    ? String.format("%s, %s", city.getName(), city.getCountryCode())
                                    : city.getName();
                            cityNames.add(display);
                        }
                        suggestions.addAll(cityNames);
                        suggestionsList.setVisible(true);
                        if (!suggestions.isEmpty()) {
                            suggestionsList.getSelectionModel().selectFirst();
                        }
                    } else {
                        suggestionsList.setVisible(false);
                    }
                });
            } catch (Exception e) {
                logger.error("Ошибка при поиске подсказок", e);
            }
        }).start();
    }

    private void loadWeatherForCurrentLocation() {
        userLogger.info("Автоматическое определение местоположения");
        showLoading(true);
        weatherInfoBox.setVisible(false);
        forecastTitle.setVisible(false);
        forecastContainer.getChildren().clear();

        new Thread(() -> {
            try {
                City currentCity = locationService.getCurrentLocationCity();
                if (currentCity != null) {
                    String cityName = currentCity.getName();
                    String countryCode = currentCity.getCountryCode();

                    Platform.runLater(() -> {
                        if (countryCode != null && !countryCode.isEmpty()) {
                            searchField.setText(cityName + ", " + countryCode);
                        } else {
                            searchField.setText(cityName);
                        }
                    });

                    Optional<WeatherData> weatherData = weatherService.getWeatherForCity(cityName, countryCode);
                    Platform.runLater(() -> {
                        showLoading(false);
                        if (weatherData.isPresent()) {
                            updateWeatherDisplay(weatherData.get());
                            weatherInfoBox.setVisible(true);
                            loadForecast(weatherData.get().getCity());
                        } else {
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
                logger.error("Ошибка при определении местоположения", e);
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

        userLogger.info("Поиск погоды для: {}", query);

        suggestionsList.setVisible(false);
        suggestions.clear();
        showLoading(true);
        weatherInfoBox.setVisible(false);
        forecastTitle.setVisible(false);
        forecastContainer.getChildren().clear();

        new Thread(() -> {
            try {
                String cityName = query;
                String countryCode = null;
                if (query.contains(",")) {
                    String[] parts = query.split(",", 2);
                    cityName = parts[0].trim();
                    if (parts.length > 1) {
                        countryCode = parts[1].trim().toUpperCase();
                    }
                }

                Optional<WeatherData> weatherData = weatherService.getWeatherForCity(cityName, countryCode);

                Platform.runLater(() -> {
                    showLoading(false);
                    if (weatherData.isPresent()) {
                        updateWeatherDisplay(weatherData.get());
                        weatherInfoBox.setVisible(true);
                        loadForecast(weatherData.get().getCity());
                    } else {
                        showAlert("Ошибка",
                                String.format("Не удалось получить погоду для: %s\n" +
                                        "Проверьте:\n" +
                                        "1. Правильность написания города\n" +
                                        "2. Код страны (например, London, GB)\n" +
                                        "3. Наличие интернета", query));
                    }
                });

            } catch (CityNotFoundException e) {
                logger.warn("Город не найден: {}", e.getMessage());
                Platform.runLater(() -> {
                    showLoading(false);
                    showAlert("Город не найден", e.getMessage());
                });
            } catch (WeatherApiException e) {
                logger.warn("Ошибка API: {}", e.getMessage());
                Platform.runLater(() -> {
                    showLoading(false);
                    showAlert("Ошибка API", e.getMessage());
                });
            } catch (Exception e) {
                logger.error("Неожиданная ошибка при поиске погоды", e);
                Platform.runLater(() -> {
                    showLoading(false);
                    showAlert("Критическая ошибка", "Произошла ошибка:\n" + e.getMessage());
                });
            }
        }).start();
    }

    private void updateWeatherDisplay(WeatherData weatherData) {
        try {
            String cityDisplay = weatherData.getCity().getName();
            String cc = weatherData.getCity().getCountryCode();
            if (cc != null && !cc.isEmpty() && !cc.equals("Unknown")) {
                cityDisplay += ", " + cc;
            }
            cityNameLabel.setText(cityDisplay);
            temperatureLabel.setText(String.format("%.1f°C", weatherData.getTemperature()));
            descriptionLabel.setText(capitalizeFirstLetter(weatherData.getDescription()));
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
            forecastTitle.setText("Прогноз на 4 дня для " + weatherData.getCity().getName());
            forecastTitle.setVisible(true);
        } catch (Exception e) {
            logger.error("Ошибка при обновлении отображения погоды", e);
        }
    }

    private void displayForecast(List<Forecast> forecasts) {
        forecastContainer.getChildren().clear();
        HBox forecastCards = new HBox(15);
        forecastCards.setAlignment(javafx.geometry.Pos.CENTER);
        forecastCards.setPadding(new Insets(10));

        for (Forecast forecast : forecasts) {
            VBox card = createForecastCard(forecast);
            forecastCards.getChildren().add(card);
        }

        forecastContainer.getChildren().add(forecastCards);
        forecastTitle.setVisible(true);
    }

    private VBox createForecastCard(Forecast forecast) {
        VBox card = new VBox(8);
        card.setAlignment(javafx.geometry.Pos.CENTER);
        card.setPadding(new Insets(15));
        card.setStyle("-fx-background-color: rgba(255, 255, 255, 0.9); " +
                "-fx-background-radius: 15; " +
                "-fx-border-radius: 15; " +
                "-fx-border-color: #3498DB; " +
                "-fx-border-width: 1;");
        card.setMinWidth(150);

        Label dayLabel = new Label(forecast.getDayOfWeek());
        dayLabel.setStyle("-fx-font-size: 18px; -fx-font-weight: bold; -fx-text-fill: #2C3E50;");
        Label dateLabel = new Label(forecast.getFormattedDate());
        dateLabel.setStyle("-fx-font-size: 14px; -fx-text-fill: #7F8C8D;");

        ImageView iconView = new ImageView();
        iconView.setFitWidth(50);
        iconView.setFitHeight(50);
        iconView.setPreserveRatio(true);
        String iconUrl = forecast.getIconUrl();
        if (iconUrl != null && !iconUrl.isEmpty()) {
            Image icon = new Image(iconUrl, true);
            iconView.setImage(icon);
        }

        Label tempLabel = new Label(forecast.getFormattedTempDay());
        tempLabel.setStyle("-fx-font-size: 24px; -fx-font-weight: bold; -fx-text-fill: #E74C3C;");
        Label tempRangeLabel = new Label(forecast.getFormattedTempRange());
        tempRangeLabel.setStyle("-fx-font-size: 12px; -fx-text-fill: #7F8C8D;");
        Label descriptionLabel = new Label(forecast.getDescription());
        descriptionLabel.setStyle("-fx-font-size: 12px; -fx-text-fill: #34495E;");
        descriptionLabel.setWrapText(true);
        descriptionLabel.setMaxWidth(120);

        VBox detailsBox = new VBox(3);
        detailsBox.setAlignment(javafx.geometry.Pos.CENTER);

        if (forecast.getPop() > 0) {
            HBox precipBox = new HBox(5);
            precipBox.setAlignment(javafx.geometry.Pos.CENTER);
            precipBox.getChildren().addAll(new Label("💧"), new Label(forecast.getFormattedPop()));
            detailsBox.getChildren().add(precipBox);
        }

        HBox humidityBox = new HBox(5);
        humidityBox.setAlignment(javafx.geometry.Pos.CENTER);
        humidityBox.getChildren().addAll(new Label("💨"), new Label(forecast.getHumidity() + "%"));
        detailsBox.getChildren().add(humidityBox);

        card.getChildren().addAll(
                dayLabel, dateLabel, iconView, tempLabel, tempRangeLabel, descriptionLabel, detailsBox
        );
        return card;
    }

    private void loadForecast(City city) {
        new Thread(() -> {
            try {
                List<Forecast> forecasts = weatherService.getForecastForCity(city);
                Platform.runLater(() -> {
                    if (!forecasts.isEmpty()) {
                        displayForecast(forecasts);
                    } else {
                        forecastTitle.setVisible(false);
                        forecastContainer.getChildren().clear();
                    }
                });
            } catch (Exception e) {
                logger.error("Ошибка при загрузке прогноза", e);
                Platform.runLater(() -> {
                    forecastTitle.setVisible(false);
                    forecastContainer.getChildren().clear();
                });
            }
        }).start();
    }

    private void showWelcomeMessage() {
        userLogger.info("Показ приветственного сообщения");
        searchField.clear();
        searchField.setPromptText("Введите город (например: Москва или London, GB)");
        showAlert("Добро пожаловать!",
                "Добро пожаловать в Weather App!\n" +
                        "Введите название города в поле поиска.\n" +
                        "Для более точного поиска укажите код страны:\n" +
                        "• Москва или London\n" +
                        "• London, GB (Великобритания)\n" +
                        "• New York, US (США)\n" +
                        "• Paris, FR (Франция)\n" +
                        "Приложение попытается определить ваш город автоматически.");
    }

    private void showLoading(boolean show) {
        loadingBox.setVisible(show);
        searchButton.setDisable(show);
    }

    private String capitalizeFirstLetter(String text) {
        if (text == null || text.isEmpty()) return text;
        return text.substring(0, 1).toUpperCase() + text.substring(1);
    }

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
        userLogger.info("Обновление погоды вручную");
        searchWeather();
    }

    @FXML
    private void onClear() {
        userLogger.info("Очистка поля поиска");
        searchField.clear();
        suggestionsList.setVisible(false);
        suggestions.clear();
        searchField.requestFocus();
    }
}