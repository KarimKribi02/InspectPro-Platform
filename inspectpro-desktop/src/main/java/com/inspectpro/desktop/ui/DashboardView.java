package com.inspectpro.desktop.ui;

import com.fasterxml.jackson.core.type.TypeReference;
import com.inspectpro.desktop.model.ContractDTO;
import com.inspectpro.desktop.model.VehicleDTO;
import com.inspectpro.desktop.service.ApiService;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.scene.chart.PieChart;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

public class DashboardView extends VBox {
    private final Label totalVehicles = new Label("…");
    private final Label availableVehicles = new Label("…");
    private final Label activeContracts = new Label("…");
    private final Label revenue = new Label("…");
    private final PieChart chart = new PieChart();
    private final Label error = new Label();

    private List<VehicleDTO> vehicles;
    private List<ContractDTO> contracts;

    public DashboardView() {
        setSpacing(20);
        Label title = new Label("Tableau de Bord");
        title.getStyleClass().add("page-title");

        HBox kpis = new HBox(16,
                kpi("Total Véhicules", totalVehicles),
                kpi("Véhicules Disponibles", availableVehicles),
                kpi("Contrats Actifs", activeContracts),
                kpi("Revenu Estimé", revenue));

        chart.setTitle("Répartition de la flotte par statut");
        chart.setLegendVisible(true);
        chart.setAnimated(false);
        VBox chartCard = new VBox(chart);
        chartCard.getStyleClass().add("card");
        chartCard.setPadding(new Insets(20));
        VBox.setVgrow(chartCard, Priority.ALWAYS);
        VBox.setVgrow(chart, Priority.ALWAYS);

        error.getStyleClass().add("error-label");
        getChildren().addAll(title, kpis, error, chartCard);
        load();
    }

    private VBox kpi(String label, Label value) {
        value.getStyleClass().add("kpi-value");
        Label l = new Label(label);
        l.getStyleClass().add("kpi-label");
        VBox card = new VBox(6, l, value);
        card.getStyleClass().add("card");
        HBox.setHgrow(card, Priority.ALWAYS);
        card.setMaxWidth(Double.MAX_VALUE);
        return card;
    }

    private void load() {
        ApiService api = ApiService.getInstance();
        api.get("/vehicles", new TypeReference<List<VehicleDTO>>() {}, list -> {
            vehicles = list;
            refreshVehicles();
        }, err -> error.setText(Ui.msg(err)));
        api.get("/contracts", new TypeReference<List<ContractDTO>>() {}, list -> {
            contracts = list;
            refreshContracts();
        }, err -> error.setText(Ui.msg(err)));
    }

    private void refreshVehicles() {
        totalVehicles.setText(String.valueOf(vehicles.size()));
        long available = vehicles.stream().filter(v -> "AVAILABLE".equalsIgnoreCase(v.getStatus())).count();
        availableVehicles.setText(String.valueOf(available));

        Map<String, Integer> counts = new TreeMap<>();
        for (VehicleDTO v : vehicles) {
            counts.merge(v.getStatus() == null ? "UNKNOWN" : v.getStatus(), 1, Integer::sum);
        }
        var data = FXCollections.<PieChart.Data>observableArrayList();
        counts.forEach((k, v) -> data.add(new PieChart.Data(k + " (" + v + ")", v)));
        chart.setData(data);
        data.forEach(d -> {
            String name = d.getName().toUpperCase();
            String color = name.startsWith("AVAILABLE") ? "#22C55E"
                    : name.startsWith("MAINTENANCE") ? "#EF4444"
                    : name.startsWith("RENTED") || name.startsWith("ACTIVE") ? "#F97316" : "#94A3B8";
            if (d.getNode() != null) d.getNode().setStyle("-fx-pie-color: " + color + ";");
            d.nodeProperty().addListener((o, a, n) -> {
                if (n != null) n.setStyle("-fx-pie-color: " + color + ";");
            });
        });
    }

    private void refreshContracts() {
        List<ContractDTO> active = contracts.stream()
                .filter(c -> "ACTIVE".equalsIgnoreCase(c.getStatus())).toList();
        activeContracts.setText(String.valueOf(active.size()));
        double total = 0;
        for (ContractDTO c : contracts) {
            if (c.getStatus() != null && c.getStatus().equalsIgnoreCase("CANCELLED")) continue;
            total += (c.getDailyRate() == null ? 0 : c.getDailyRate()) * days(c);
        }
        revenue.setText(String.format("%,.0f MAD", total));
    }

    static long days(ContractDTO c) {
        try {
            LocalDate s = LocalDate.parse(c.getStartDate().substring(0, 10));
            LocalDate e = LocalDate.parse(c.getEndDate().substring(0, 10));
            return Math.max(1, ChronoUnit.DAYS.between(s, e));
        } catch (Exception ex) {
            return 1;
        }
    }
}

