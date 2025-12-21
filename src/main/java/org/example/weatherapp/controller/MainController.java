package org.example.weatherapp.controller;

import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;

public class MainController {  // ← Имя класса MainController
    @FXML
    private Button testButton;

    @FXML
    private Label statusLabel;

    private int clickCount = 0;

    @FXML
    public void initialize() {
        System.out.println("MainController инициализирован");

        testButton.setOnAction(event -> {
            clickCount++;
            System.out.println("Кнопка нажата: " + clickCount + " раз");
            statusLabel.setText("Нажато: " + clickCount + " раз");
            testButton.setText("Тест (" + clickCount + ")");
        });
    }
}