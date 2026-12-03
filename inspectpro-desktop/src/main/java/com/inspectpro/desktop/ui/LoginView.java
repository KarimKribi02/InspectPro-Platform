package com.inspectpro.desktop.ui;

import com.inspectpro.desktop.service.ApiService;
import com.inspectpro.desktop.service.SessionManager;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

public class LoginView extends StackPane {

    public LoginView(Runnable onSuccess) {
        getStyleClass().add("login-bg");

        Label title = new Label("InspectPro Admin");
        title.getStyleClass().add("page-title");
        Label subtitle = new Label("Connectez-vous au back-office");
        subtitle.getStyleClass().add("muted");

        TextField email = new TextField("admin@inspectpro.ma");
        PasswordField password = new PasswordField();
        password.setText("123456");
        Label error = new Label();
        error.getStyleClass().add("error-label");
        error.setWrapText(true);

        Button login = new Button("Se connecter");
        login.getStyleClass().add("primary-button");
        login.setMaxWidth(Double.MAX_VALUE);
        login.setDefaultButton(true);

        login.setOnAction(e -> {
            error.setText("");
            login.setDisable(true);
            login.setText("Connexion...");
            ApiService.getInstance().login(email.getText().trim(), password.getText(),
                    token -> {
                        SessionManager.setToken(token);
                        SessionManager.setEmail(email.getText().trim());
                        onSuccess.run();
                    },
                    err -> {
                        login.setDisable(false);
                        login.setText("Se connecter");
                        error.setText(Ui.msg(err));
                    });
        });

        VBox card = new VBox(16, title, subtitle,
                Ui.field("Email", email), Ui.field("Mot de passe", password), error, login);
        card.getStyleClass().add("login-card");
        card.setMaxWidth(400);
        card.setMaxHeight(VBox.USE_PREF_SIZE);
        card.setAlignment(Pos.CENTER_LEFT);
        card.setPadding(new Insets(40));

        getChildren().add(card);
        StackPane.setAlignment(card, Pos.CENTER);
    }
}

