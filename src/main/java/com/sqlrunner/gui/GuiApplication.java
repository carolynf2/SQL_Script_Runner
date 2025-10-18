package com.sqlrunner.gui;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.io.IOException;

/**
 * JavaFX GUI application for SQL Script Runner.
 */
public class GuiApplication extends Application {

    @Override
    public void start(Stage primaryStage) throws IOException {
        FXMLLoader loader = new FXMLLoader(
                getClass().getResource("/fxml/MainWindow.fxml")
        );

        Parent root = loader.load();

        Scene scene = new Scene(root, 1000, 700);

        primaryStage.setTitle("SQL Script Runner & Batch Executor");
        primaryStage.setScene(scene);
        primaryStage.setMinWidth(800);
        primaryStage.setMinHeight(600);
        primaryStage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
