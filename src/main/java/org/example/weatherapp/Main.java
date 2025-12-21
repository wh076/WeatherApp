package org.example.weatherapp;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.stage.Stage;

public class Main extends Application {

    @Override
    public void start(Stage primaryStage) throws Exception {
        System.out.println("Запуск WeatherApp");

        try {
            // Загружаем FXML
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/view/weather-view.fxml"));
            Parent root = loader.load();

            // Настраиваем сцену
            Scene scene = new Scene(root, 900, 700);

            // Настраиваем окно
            primaryStage.setTitle("Weather App");
            primaryStage.setScene(scene);
            primaryStage.setMinWidth(800);
            primaryStage.setMinHeight(600);

            // Показываем окно
            primaryStage.show();

            System.out.println("Приложение успешно запущено");

        } catch (Exception e) {
            System.err.println("Ошибка при запуске приложения: " + e.getMessage());
            e.printStackTrace();
            showErrorDialog("Ошибка запуска",
                    "Не удалось запустить приложение:\n" + e.getMessage());
        }
    }

    private void showErrorDialog(String title, String message) {
        javafx.application.Platform.runLater(() -> {
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle(title);
            alert.setHeaderText(null);
            alert.setContentText(message);
            alert.showAndWait();
        });
    }

    public static void main(String[] args) {
        launch(args);
    }
}