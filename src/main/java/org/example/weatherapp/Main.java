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
            // ВАЖНО: путь должен быть /view/main-view.fxml
            FXMLLoader fxmlLoader = new FXMLLoader(Main.class.getResource("/view/main-view.fxml"));
            Parent root = fxmlLoader.load();

            Scene scene = new Scene(root, 800, 600);
            stage.setTitle("Weather App");
            stage.setScene(scene);
            stage.show();

            logger.info("Главное окно успешно загружено");

        } catch (Exception e) {
            logger.error("Ошибка при запуске приложения", e);
            throw e;
        }
    }

    public static void main(String[] args) {
        logger.info("Точка входа в приложение");
        launch();
    }
}