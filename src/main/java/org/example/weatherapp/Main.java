package org.example.weatherapp;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;
import javafx.geometry.Insets;
import javafx.stage.Stage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class Main extends Application {
    private static final Logger logger = LoggerFactory.getLogger(Main.class);

    @Override
    public void start(Stage stage) {
        logger.info("Запуск JavaFX приложения...");

        try {
            // Сначала пробуем загрузить новый интерфейс погоды
            FXMLLoader fxmlLoader = new FXMLLoader(Main.class.getResource("/view/weather-view.fxml"));
            Parent root = fxmlLoader.load();

            Scene scene = new Scene(root, 900, 700);

            stage.setTitle("🌤️ Weather App - Прогноз погоды");
            stage.setScene(scene);
            stage.show();

            logger.info("Главное окно успешно загружено");

        } catch (Exception e) {
            logger.error("Ошибка при запуске приложения: {}", e.getMessage());

            // Пробуем загрузить простой интерфейс в случае ошибки
            try {
                logger.info("Пробуем загрузить simple fallback интерфейс...");
                FXMLLoader fallbackLoader = new FXMLLoader(Main.class.getResource("/view/simple-view.fxml"));
                Parent fallbackRoot = fallbackLoader.load();
                Scene fallbackScene = new Scene(fallbackRoot, 600, 400);
                stage.setTitle("Weather App (упрощенный режим)");
                stage.setScene(fallbackScene);
                stage.show();
                logger.info("Simple fallback интерфейс успешно загружен");
            } catch (Exception ex) {
                logger.error("Критическая ошибка: не удалось загрузить ни один интерфейс", ex);
                showSimpleError(stage);
            }
        }
    }

    private void showSimpleError(Stage stage) {
        VBox vbox = new VBox();
        vbox.setSpacing(10);
        vbox.setPadding(new Insets(20));
        vbox.getChildren().add(new Label("❌ Ошибка загрузки интерфейса"));
        vbox.getChildren().add(new Label("Запустите приложение через Launcher"));

        Scene errorScene = new Scene(vbox, 400, 200);
        stage.setScene(errorScene);
        stage.setTitle("Weather App - Ошибка");
        stage.show();
    }

    public static void main(String[] args) {
        logger.info("Точка входа в приложение");
        launch();
    }
}