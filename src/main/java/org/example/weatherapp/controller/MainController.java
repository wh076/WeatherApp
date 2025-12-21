package org.example.weatherapp.controller;

import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class MainController {
    private static final Logger logger = LoggerFactory.getLogger(MainController.class);
    private static final Logger userLogger = LoggerFactory.getLogger("USER");

    // ВАЖНО: Эти поля должны быть аннотированы @FXML
    @FXML
    private Button testButton;

    @FXML
    private Label statusLabel;

    private int clickCount = 0;

    @FXML
    public void initialize() {
        logger.info("MainController инициализирован");
        userLogger.info("Пользовательский интерфейс загружен");

        // Настройка кнопки
        testButton.setOnAction(event -> {
            clickCount++;
            userLogger.info("Пользователь нажал кнопку ({} раз)", clickCount);
            statusLabel.setText("Нажато: " + clickCount + " раз");
            testButton.setText("Тест (" + clickCount + ")");

            if (clickCount >= 3) {
                logger.warn("Активное тестирование: {} нажатий", clickCount);
            }
        });

        logger.debug("Кнопка настроена");
    }
}