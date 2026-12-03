package com.inspectpro.desktop.ui;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

public class MainLayout extends BorderPane {
    private final StackPane content = new StackPane();
    private final List<Button> navButtons = new ArrayList<>();

    public MainLayout(Runnable onLogout) {
        getStyleClass().add("main-bg");

        Label title = new Label("InspectPro");
        title.getStyleClass().add("sidebar-title");
        Label sub = new Label("Back-Office Admin");
        sub.getStyleClass().add("sidebar-subtitle");
        VBox brand = new VBox(2, title, sub);
        brand.setPadding(new Insets(0, 0, 24, 8));

        VBox sidebar = new VBox(6, brand);
        sidebar.getStyleClass().add("sidebar");
        sidebar.setPrefWidth(250);
        sidebar.setMinWidth(250);

        addNav(sidebar, "Tableau de Bord", DashboardView::new);
        addNav(sidebar, "Flotte Véhicules", VehiclesView::new);
        addNav(sidebar, "Contrats & Locations", ContractsView::new);
        addNav(sidebar, "Inspections & Litiges", InspectionsView::new);

        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);
        Button logout = new Button("Déconnexion");
        logout.getStyleClass().add("logout-button");
        logout.setMaxWidth(Double.MAX_VALUE);
        logout.setOnAction(e -> onLogout.run());
        sidebar.getChildren().addAll(spacer, logout);

        content.setPadding(new Insets(28));
        setLeft(sidebar);
        setCenter(content);

        navButtons.get(0).fire();
    }

    private void addNav(VBox sidebar, String text, Supplier<Node> viewFactory) {
        Button b = new Button(text);
        b.getStyleClass().add("nav-button");
        b.setMaxWidth(Double.MAX_VALUE);
        b.setAlignment(Pos.CENTER_LEFT);
        b.setOnAction(e -> {
            navButtons.forEach(x -> x.getStyleClass().remove("nav-button-active"));
            b.getStyleClass().add("nav-button-active");
            content.getChildren().setAll(viewFactory.get());
        });
        navButtons.add(b);
        sidebar.getChildren().add(b);
    }
}

