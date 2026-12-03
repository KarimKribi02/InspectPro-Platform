package com.inspectpro.desktop;

import com.inspectpro.desktop.service.SessionManager;
import com.inspectpro.desktop.ui.LoginView;
import com.inspectpro.desktop.ui.MainLayout;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.stage.Stage;

public class InspectProDesktopApp extends Application {
    private Stage stage;

    @Override
    public void start(Stage primaryStage) {
        this.stage = primaryStage;
        stage.setTitle("InspectPro Admin");
        stage.setMinWidth(1000);
        stage.setMinHeight(650);
        showLogin();
        stage.show();
    }

    private void showLogin() {
        SessionManager.clear();
        setRoot(new LoginView(this::showMain));
    }

    private void showMain() {
        setRoot(new MainLayout(this::showLogin));
    }

    private void setRoot(javafx.scene.Parent root) {
        Scene scene = stage.getScene();
        if (scene == null) {
            scene = new Scene(root, 1280, 800);
            scene.getStylesheets().add(getClass().getResource("/styles.css").toExternalForm());
            stage.setScene(scene);
        } else {
            scene.setRoot(root);
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}

