package org.example.weatherapp;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;

public class Main extends Application {
    private static final Logger logger = LoggerFactory.getLogger(Main.class);

    @Override
    public void start(Stage stage) throws IOException {
        logger.info("Запуск JavaFX приложения...");

        try {
            // Загружаем новый FXML с интерфейсом погоды
            FXMLLoader fxmlLoader = new FXMLLoader(Main.class.getResource("/view/weather-view.fxml"));
            Parent root = fxmlLoader.load();

            Scene scene = new Scene(root, 900, 700);

            // Настройка сцены для закрытия
            stage.setOnCloseRequest(event -> {
                org.example.weatherapp.controller.MainController controller = fxmlLoader.getController();
                if (controller != null) {
                    controller.shutdown();
                }
            });

            stage.setTitle("🌤️ Weather App - Прогноз погоды");
            stage.setScene(scene);
            stage.show();

            logger.info("Главное окно успешно загружено");

        } catch (Exception e) {
            logger.error("Ошибка при запуске приложения", e);
            // Пробуем загрузить старый интерфейс в случае ошибки
            try {
                FXMLLoader fallbackLoader = new FXMLLoader(Main.class.getResource("/view/main-view.fxml"));
                Parent fallbackRoot = fallbackLoader.load();
                Scene fallbackScene = new Scene(fallbackRoot, 800, 600);
                stage.setTitle("Weather App (режим совместимости)");
                stage.setScene(fallbackScene);
                stage.show();
                logger.warn("Загружен fallback интерфейс из-за ошибки: {}", e.getMessage());
            } catch (Exception ex) {
                logger.error("Критическая ошибка: не удалось загрузить ни один интерфейс", ex);
                throw ex;
            }
        }
    }

    public static void main(String[] args) {
        logger.info("Точка входа в приложение");
        launch();
    }
}