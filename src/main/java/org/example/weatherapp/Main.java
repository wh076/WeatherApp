package org.example.weatherapp;  // ← В корне пакета, не в controller!

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

public class Main extends Application {  // ← Имя класса Main
    @Override
    public void start(Stage stage) throws Exception {
        Parent root = FXMLLoader.load(getClass().getResource("/view/main-view.fxml"));
        stage.setTitle("Weather App");
        stage.setScene(new Scene(root, 800, 600));
        stage.show();
        System.out.println("Приложение запущено");
    }

    public static void main(String[] args) {
        launch(args);
    }
}