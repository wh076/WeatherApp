package org.example.weatherapp.controller;

import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.VBox;
import org.example.weatherapp.model.City;
import org.example.weatherapp.model.WeatherData;
import org.example.weatherapp.service.DatabaseService;
import org.example.weatherapp.service.GeocodingService;
import org.example.weatherapp.service.WeatherService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class MainController {
    private static final Logger logger = LoggerFactory.getLogger(MainController.class);
    private static final Logger userLogger = LoggerFactory.getLogger("USER");

    // Сервисы
    private DatabaseService databaseService;
    private GeocodingService geocodingService;
    private WeatherService weatherService;

    // Элементы интерфейса (могут быть null в старом FXML)
    @FXML private TextField searchField;
    @FXML private ListView<String> suggestionsList;
    @FXML private Button searchButton;

    @FXML private Label cityNameLabel;
    @FXML private Label temperatureLabel;
    @FXML private Label descriptionLabel;
    @FXML private ImageView weatherIcon;

    @FXML private Label feelsLikeLabel;
    @FXML private Label humidityLabel;
    @FXML private Label pressureLabel;
    @FXML private Label windLabel;
    @FXML private Label visibilityLabel;

    @FXML private Label sunriseLabel;
    @FXML private Label sunsetLabel;

    @FXML private VBox weatherInfoBox;
    @FXML private VBox loadingBox;
    @FXML private ProgressIndicator loadingIndicator;

    private ObservableList<String> suggestions = FXCollections.observableArrayList();
    private ScheduledExecutorService executorService;

    @FXML
    public void initialize() {
        logger.info("MainController инициализация...");

        try {
            // Инициализация сервисов
            databaseService = new DatabaseService();
            geocodingService = new GeocodingService();
            weatherService = new WeatherService(databaseService, geocodingService);

            // Настройка интерфейса (если есть элементы FXML)
            setupUI();

            // Тестирование соединений
            testConnections();

            // Загрузка погоды для последнего города
            loadLastCityWeather();

            logger.info("MainController успешно инициализирован");

        } catch (Exception e) {
            logger.error("Ошибка инициализации MainController", e);
            showError("Ошибка инициализации приложения");
        }
    }

    private void setupUI() {
        logger.debug("Настройка пользовательского интерфейса");

        // Настройка поиска только если есть поле searchField
        if (searchField != null) {
            searchField.textProperty().addListener((observable, oldValue, newValue) -> {
                if (newValue != null && newValue.length() >= 2) {
                    // Создаем final копию для использования в лямбде
                    final String searchQuery = newValue;
                    updateSuggestions(searchQuery);
                } else {
                    suggestions.clear();
                    if (suggestionsList != null) {
                        suggestionsList.setVisible(false);
                    }
                }
            });

            // Настройка поля поиска для работы по Enter
            searchField.setOnAction(event -> searchWeather());
        }

        if (suggestionsList != null) {
            suggestionsList.setItems(suggestions);
            suggestionsList.setVisible(false);

            suggestionsList.setOnMouseClicked(event -> {
                String selected = suggestionsList.getSelectionModel().getSelectedItem();
                if (selected != null && searchField != null) {
                    searchField.setText(selected);
                    suggestionsList.setVisible(false);
                    searchWeather();
                }
            });
        }

        if (searchButton != null) {
            searchButton.setOnAction(event -> searchWeather());
        }

        // Скрываем информацию о погоде до первого поиска
        if (weatherInfoBox != null) {
            weatherInfoBox.setVisible(false);
        }
        if (loadingIndicator != null) {
            loadingIndicator.setVisible(false);
        }
        if (loadingBox != null) {
            loadingBox.setVisible(true);
        }
    }

    private void testConnections() {
        logger.info("Тестирование соединений...");

        try {
            boolean apiOk = weatherService.testApiConnection();
            boolean geoOk = geocodingService.testGeocoding();

            if (apiOk && geoOk) {
                userLogger.info("Все сервисы работают корректно");
            } else {
                userLogger.warn("Некоторые сервисы могут работать некорректно");
            }
        } catch (Exception e) {
            logger.error("Ошибка тестирования соединений: {}", e.getMessage());
        }
    }

    private void updateSuggestions(final String query) {
        logger.debug("Обновление предложений для: {}", query);

        if (executorService == null) {
            executorService = Executors.newSingleThreadScheduledExecutor();
        }

        // query уже final, поэтому можно использовать в лямбде
        executorService.schedule(() -> {
            try {
                List<String> citySuggestions = geocodingService.getCitySuggestions(query);

                Platform.runLater(() -> {
                    suggestions.setAll(citySuggestions);
                    if (suggestionsList != null) {
                        suggestionsList.setVisible(!suggestions.isEmpty());
                    }
                });

            } catch (Exception e) {
                logger.error("Ошибка получения предложений: {}", e.getMessage());
            }
        }, 300, TimeUnit.MILLISECONDS);
    }

    @FXML
    private void searchWeather() {
        if (searchField == null) {
            showError("Поле поиска не доступно");
            return;
        }

        String query = searchField.getText();

        if (query == null || query.trim().isEmpty()) {
            showAlert("Введите название города");
            return;
        }

        final String finalQuery = query.trim(); // Создаем final копию

        logger.info("Поиск погоды для: {}", finalQuery);
        userLogger.info("Пользователь ищет погоду для: {}", finalQuery);

        // Показываем индикатор загрузки
        if (loadingIndicator != null) {
            loadingIndicator.setVisible(true);
        }
        if (weatherInfoBox != null) {
            weatherInfoBox.setVisible(false);
        }
        if (loadingBox != null) {
            loadingBox.setVisible(false);
        }

        // Выполняем поиск в отдельном потоке
        new Thread(() -> {
            try {
                // Используем final копию
                WeatherData weatherData = weatherService.getCurrentWeather(finalQuery);

                Platform.runLater(() -> {
                    updateWeatherDisplay(weatherData);
                    if (loadingIndicator != null) {
                        loadingIndicator.setVisible(false);
                    }
                    if (weatherInfoBox != null) {
                        weatherInfoBox.setVisible(true);
                    }
                    if (loadingBox != null) {
                        loadingBox.setVisible(false);
                    }
                });

            } catch (Exception e) {
                Platform.runLater(() -> {
                    if (loadingIndicator != null) {
                        loadingIndicator.setVisible(false);
                    }
                    if (loadingBox != null) {
                        loadingBox.setVisible(true);
                    }
                    showError("Не удалось получить погоду для: " + finalQuery + "\n" + e.getMessage());
                });
                logger.error("Ошибка поиска погоды: {}", e.getMessage());
            }
        }).start();
    }

    private void loadLastCityWeather() {
        logger.info("Загрузка погоды для последнего города");

        if (loadingIndicator != null) {
            loadingIndicator.setVisible(true);
        }
        if (weatherInfoBox != null) {
            weatherInfoBox.setVisible(false);
        }
        if (loadingBox != null) {
            loadingBox.setVisible(false);
        }

        new Thread(() -> {
            try {
                WeatherData weatherData = weatherService.getLastCityWeather();

                Platform.runLater(() -> {
                    updateWeatherDisplay(weatherData);
                    if (loadingIndicator != null) {
                        loadingIndicator.setVisible(false);
                    }
                    if (weatherInfoBox != null) {
                        weatherInfoBox.setVisible(true);
                    }
                    if (loadingBox != null) {
                        loadingBox.setVisible(false);
                    }

                    // Заполняем поле поиска
                    if (weatherData.getCity() != null && searchField != null) {
                        searchField.setText(weatherData.getCity().getName());
                    }
                });

            } catch (Exception e) {
                Platform.runLater(() -> {
                    if (loadingIndicator != null) {
                        loadingIndicator.setVisible(false);
                    }
                    if (loadingBox != null) {
                        loadingBox.setVisible(true);
                    }
                    logger.warn("Не удалось загрузить погоду последнего города: {}", e.getMessage());
                });
            }
        }).start();
    }

    private void updateWeatherDisplay(WeatherData weatherData) {
        logger.debug("Обновление отображения погоды");

        City city = weatherData.getCity();

        if (city != null) {
            // Основная информация
            if (cityNameLabel != null) {
                cityNameLabel.setText(city.getName() + ", " + city.getCountry());
            }

            if (temperatureLabel != null) {
                temperatureLabel.setText(weatherData.getFormattedTemperature());
            }

            if (descriptionLabel != null) {
                descriptionLabel.setText(weatherData.getDescription());
            }

            // Иконка погоды
            try {
                String iconUrl = weatherData.getIconUrl();
                if (iconUrl != null && weatherIcon != null) {
                    Image image = new Image(iconUrl, true);
                    weatherIcon.setImage(image);
                }
            } catch (Exception e) {
                logger.error("Ошибка загрузки иконки: {}", e.getMessage());
            }

            // Детали
            if (feelsLikeLabel != null) {
                feelsLikeLabel.setText("Ощущается: " + weatherData.getFormattedFeelsLike());
            }

            if (humidityLabel != null) {
                humidityLabel.setText("Влажность: " + weatherData.getHumidity() + "%");
            }

            if (pressureLabel != null) {
                pressureLabel.setText("Давление: " + weatherData.getFormattedPressure());
            }

            if (windLabel != null) {
                String windDirection = weatherData.getWindDirection() != null ? weatherData.getWindDirection() : "";
                windLabel.setText("Ветер: " + weatherData.getFormattedWindSpeed() + ", " + windDirection);
            }

            if (visibilityLabel != null && weatherData.getVisibility() > 0) {
                visibilityLabel.setText("Видимость: " + weatherData.getVisibility() + " км");
            }

            if (sunriseLabel != null && weatherData.getSunrise() != null) {
                sunriseLabel.setText("Восход: " + weatherData.getSunrise());
            }

            if (sunsetLabel != null && weatherData.getSunset() != null) {
                sunsetLabel.setText("Закат: " + weatherData.getSunset());
            }

            userLogger.info("Погода обновлена: {}", weatherData.toString());
        }
    }

    private void showAlert(final String message) {
        Platform.runLater(() -> {
            Alert alert = new Alert(Alert.AlertType.INFORMATION);
            alert.setTitle("Информация");
            alert.setHeaderText(null);
            alert.setContentText(message);
            alert.showAndWait();
        });
    }

    private void showError(final String message) {
        Platform.runLater(() -> {
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle("Ошибка");
            alert.setHeaderText(null);
            alert.setContentText(message);
            alert.showAndWait();
        });
    }

    @FXML
    private void onRefresh() {
        logger.info("Обновление погоды");
        userLogger.info("Пользователь обновил погоду");
        searchWeather();
    }

    @FXML
    private void onClearSearch() {
        if (searchField != null) {
            searchField.clear();
        }
        suggestions.clear();
        if (suggestionsList != null) {
            suggestionsList.setVisible(false);
        }
    }

    /**
     * Метод для корректного завершения работы контроллера
     */
    public void shutdown() {
        logger.info("Завершение работы MainController");

        if (executorService != null) {
            executorService.shutdown();
            try {
                if (!executorService.awaitTermination(3, TimeUnit.SECONDS)) {
                    executorService.shutdownNow();
                }
            } catch (InterruptedException e) {
                executorService.shutdownNow();
                Thread.currentThread().interrupt();
            }
        }

        if (databaseService != null) {
            databaseService.close();
        }
    }
}