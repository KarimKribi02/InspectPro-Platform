package com.inspectpro.desktop.ui;

import com.fasterxml.jackson.core.type.TypeReference;
import com.inspectpro.desktop.model.VehicleDTO;
import com.inspectpro.desktop.service.ApiService;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class VehiclesView extends VBox {
    private final TableView<VehicleDTO> table = new TableView<>();
    private final ObservableList<VehicleDTO> items = FXCollections.observableArrayList();
    private final Label status = new Label();

    public VehiclesView() {
        setSpacing(16);
        Label title = new Label("Flotte Véhicules");
        title.getStyleClass().add("page-title");
        status.getStyleClass().add("error-label");

        buildTable();

        HBox body = new HBox(20, table, buildForm());
        VBox.setVgrow(body, Priority.ALWAYS);
        HBox.setHgrow(table, Priority.ALWAYS);
        getChildren().addAll(title, status, body);
        refresh();
    }

    private void buildTable() {
        TableColumn<VehicleDTO, String> id = col("ID", v -> Ui.str(v.getId()), 60);
        TableColumn<VehicleDTO, String> brand = col("Marque", VehicleDTO::getBrand, 110);
        TableColumn<VehicleDTO, String> model = col("Modèle", VehicleDTO::getModel, 110);
        TableColumn<VehicleDTO, String> plate = col("Immatriculation", VehicleDTO::getLicensePlate, 140);
        TableColumn<VehicleDTO, String> km = col("Kilométrage", v -> Ui.num(v.getMileage()), 100);
        TableColumn<VehicleDTO, String> fuel = col("Carburant (%)", v -> Ui.num(v.getFuelLevel()), 100);
        TableColumn<VehicleDTO, String> st = col("Statut", VehicleDTO::getStatus, 120);
        Ui.statusColumn(st);
        table.getColumns().addAll(List.of(id, brand, model, plate, km, fuel, st));
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        table.setItems(items);
        table.setPlaceholder(new Label("Aucun véhicule"));
    }

    private TableColumn<VehicleDTO, String> col(String name, java.util.function.Function<VehicleDTO, String> f, double w) {
        TableColumn<VehicleDTO, String> c = new TableColumn<>(name);
        c.setCellValueFactory(d -> new SimpleStringProperty(f.apply(d.getValue())));
        c.setPrefWidth(w);
        return c;
    }

    private VBox buildForm() {
        TextField brand = new TextField();
        TextField model = new TextField();
        TextField plate = new TextField();
        TextField km = new TextField();
        TextField fuel = new TextField("100");
        Button add = new Button("Ajouter Véhicule");
        add.getStyleClass().add("primary-button");
        add.setMaxWidth(Double.MAX_VALUE);

        Label t = new Label("Ajout rapide");
        t.getStyleClass().add("section-title");
        VBox form = new VBox(12, t, Ui.field("Marque", brand), Ui.field("Modèle", model),
                Ui.field("Immatriculation", plate), Ui.field("Kilométrage", km),
                Ui.field("Carburant (%)", fuel), add);
        form.getStyleClass().add("card");
        form.setPrefWidth(300);
        form.setMinWidth(300);
        form.setMaxHeight(VBox.USE_PREF_SIZE);
        form.setPadding(new Insets(20));

        add.setOnAction(e -> {
            Map<String, Object> body = new LinkedHashMap<>();
            try {
                if (brand.getText().isBlank() || model.getText().isBlank() || plate.getText().isBlank()) {
                    Ui.error("Marque, modèle et immatriculation sont obligatoires.");
                    return;
                }
                body.put("brand", brand.getText().trim());
                body.put("model", model.getText().trim());
                body.put("licensePlate", plate.getText().trim());
                body.put("mileage", Double.parseDouble(km.getText().isBlank() ? "0" : km.getText().trim().replace(',', '.')));
                body.put("fuelLevel", Double.parseDouble(fuel.getText().isBlank() ? "100" : fuel.getText().trim().replace(',', '.')));
                body.put("status", "AVAILABLE");
            } catch (NumberFormatException ex) {
                Ui.error("Kilométrage et carburant doivent être numériques.");
                return;
            }
            add.setDisable(true);
            ApiService.getInstance().post("/vehicles", body, VehicleDTO.class, v -> {
                add.setDisable(false);
                brand.clear(); model.clear(); plate.clear(); km.clear(); fuel.setText("100");
                refresh();
            }, err -> {
                add.setDisable(false);
                Ui.error(Ui.msg(err));
            });
        });
        return form;
    }

    private void refresh() {
        status.setText("");
        ApiService.getInstance().get("/vehicles", new TypeReference<List<VehicleDTO>>() {},
                items::setAll, err -> status.setText(Ui.msg(err)));
    }
}

