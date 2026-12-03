package com.inspectpro.desktop.ui;

import com.fasterxml.jackson.core.type.TypeReference;
import com.inspectpro.desktop.model.ContractDTO;
import com.inspectpro.desktop.model.VehicleDTO;
import com.inspectpro.desktop.service.ApiService;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

public class ContractsView extends VBox {
    private final TableView<ContractDTO> table = new TableView<>();
    private final ObservableList<ContractDTO> items = FXCollections.observableArrayList();
    private final ObservableList<VehicleDTO> availableVehicles = FXCollections.observableArrayList();
    private final Label status = new Label();

    public ContractsView() {
        setSpacing(16);
        Label title = new Label("Contrats & Locations");
        title.getStyleClass().add("page-title");
        status.getStyleClass().add("error-label");
        buildTable();

        ScrollPane formScroll = new ScrollPane(buildForm());
        formScroll.setFitToWidth(true);
        formScroll.setPrefWidth(330);
        formScroll.setMinWidth(330);
        formScroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);

        HBox body = new HBox(20, table, formScroll);
        VBox.setVgrow(body, Priority.ALWAYS);
        HBox.setHgrow(table, Priority.ALWAYS);
        getChildren().addAll(title, status, body);
        refresh();
    }

    private void buildTable() {
        TableColumn<ContractDTO, String> id = col("ID", c -> Ui.str(c.getId()), 50);
        TableColumn<ContractDTO, String> client = col("Client", ContractDTO::getClientName, 130);
        TableColumn<ContractDTO, String> cin = col("CIN", ContractDTO::getClientCin, 90);
        TableColumn<ContractDTO, String> veh = col("Véhicule", c -> c.getVehicle() != null
                ? c.getVehicle().toString() : "", 180);
        TableColumn<ContractDTO, String> dates = col("Dates", c -> shortDate(c.getStartDate()) + " → " + shortDate(c.getEndDate()), 170);
        TableColumn<ContractDTO, String> rate = col("Tarif/jour", c -> Ui.num(c.getDailyRate()), 90);
        TableColumn<ContractDTO, String> dep = col("Caution", c -> Ui.num(c.getDeposit()), 90);
        TableColumn<ContractDTO, String> st = col("Statut", ContractDTO::getStatus, 100);
        Ui.statusColumn(st);
        table.getColumns().addAll(List.of(id, client, cin, veh, dates, rate, dep, st));
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        table.setItems(items);
        table.setPlaceholder(new Label("Aucun contrat"));
    }

    private static String shortDate(String s) {
        if (s == null) return "";
        return s.length() >= 10 ? s.substring(0, 10) : s;
    }

    private TableColumn<ContractDTO, String> col(String name, Function<ContractDTO, String> f, double w) {
        TableColumn<ContractDTO, String> c = new TableColumn<>(name);
        c.setCellValueFactory(d -> new SimpleStringProperty(f.apply(d.getValue())));
        c.setPrefWidth(w);
        return c;
    }

    private VBox buildForm() {
        ComboBox<VehicleDTO> vehicle = new ComboBox<>(availableVehicles);
        vehicle.setPromptText("Véhicule disponible");
        vehicle.setMaxWidth(Double.MAX_VALUE);
        TextField client = new TextField();
        TextField cin = new TextField();
        TextField phone = new TextField();
        TextField days = new TextField("1");
        TextField rate = new TextField();
        TextField deposit = new TextField();
        Button create = new Button("Créer le contrat");
        create.getStyleClass().add("primary-button");
        create.setMaxWidth(Double.MAX_VALUE);

        Label t = new Label("Nouveau contrat");
        t.getStyleClass().add("section-title");
        VBox form = new VBox(12, t, Ui.field("Véhicule", vehicle), Ui.field("Client", client),
                Ui.field("CIN", cin), Ui.field("Téléphone", phone), Ui.field("Durée (jours)", days),
                Ui.field("Tarif / jour", rate), Ui.field("Caution", deposit), create);
        form.getStyleClass().add("card");
        form.setPadding(new Insets(20));

        create.setOnAction(e -> {
            VehicleDTO v = vehicle.getValue();
            if (v == null || client.getText().isBlank() || cin.getText().isBlank()) {
                Ui.error("Véhicule, client et CIN sont obligatoires.");
                return;
            }
            Map<String, Object> body = new LinkedHashMap<>();
            try {
                int d = Integer.parseInt(days.getText().trim());
                if (d < 1) throw new NumberFormatException();
                body.put("vehicle", Map.of("id", v.getId()));
                body.put("clientName", client.getText().trim());
                body.put("clientCin", cin.getText().trim());
                body.put("clientPhone", phone.getText().trim());
                LocalDateTime start = LocalDateTime.now().withNano(0);
                body.put("startDate", start.toString());
                body.put("endDate", start.plusDays(d).toString());
                body.put("status", "RESERVED");
                body.put("dailyRate", Double.parseDouble(rate.getText().trim().replace(',', '.')));
                body.put("deposit", Double.parseDouble(deposit.getText().isBlank() ? "0" : deposit.getText().trim().replace(',', '.')));
            } catch (NumberFormatException ex) {
                Ui.error("Durée (entier ≥ 1), tarif et caution doivent être numériques.");
                return;
            }
            create.setDisable(true);
            ApiService.getInstance().post("/contracts", body, ContractDTO.class, c -> {
                create.setDisable(false);
                client.clear(); cin.clear(); phone.clear(); days.setText("1"); rate.clear(); deposit.clear();
                vehicle.getSelectionModel().clearSelection();
                refresh();
            }, err -> {
                create.setDisable(false);
                Ui.error(Ui.msg(err));
            });
        });
        return form;
    }

    private void refresh() {
        status.setText("");
        ApiService api = ApiService.getInstance();
        api.get("/contracts", new TypeReference<List<ContractDTO>>() {},
                items::setAll, err -> status.setText(Ui.msg(err)));
        api.get("/vehicles", new TypeReference<List<VehicleDTO>>() {},
                list -> availableVehicles.setAll(list.stream()
                        .filter(v -> "AVAILABLE".equalsIgnoreCase(v.getStatus())).toList()),
                err -> status.setText(Ui.msg(err)));
    }
}

