package com.inspectpro.desktop.ui;

import com.fasterxml.jackson.core.type.TypeReference;
import com.inspectpro.desktop.model.ContractDTO;
import com.inspectpro.desktop.model.DamageDTO;
import com.inspectpro.desktop.model.InspectionDTO;
import com.inspectpro.desktop.service.ApiService;
import javafx.collections.FXCollections;
import javafx.scene.Node;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.util.List;

public class InspectionsView extends VBox {
    private final ComboBox<ContractDTO> contracts = new ComboBox<>();
    private final VBox results = new VBox(16);
    private final Label status = new Label();

    public InspectionsView() {
        setSpacing(16);
        Label title = new Label("Inspections & Litiges");
        title.getStyleClass().add("page-title");
        status.getStyleClass().add("error-label");

        contracts.setPromptText("Sélectionner un contrat");
        contracts.setPrefWidth(420);
        contracts.valueProperty().addListener((o, a, c) -> {
            if (c != null) loadInspections(c);
        });
        HBox bar = new HBox(12, new Label("Contrat :"), contracts);
        bar.setAlignment(javafx.geometry.Pos.CENTER_LEFT);

        ScrollPane scroll = new ScrollPane(results);
        scroll.setFitToWidth(true);
        VBox.setVgrow(scroll, Priority.ALWAYS);
        results.getChildren().add(muted("Sélectionnez un contrat pour afficher son historique d'inspections."));

        getChildren().addAll(title, bar, status, scroll);

        ApiService.getInstance().get("/contracts", new TypeReference<List<ContractDTO>>() {},
                list -> contracts.setItems(FXCollections.observableArrayList(list)),
                err -> status.setText(Ui.msg(err)));
    }

    private Label muted(String text) {
        Label l = new Label(text);
        l.getStyleClass().add("muted");
        return l;
    }

    private void loadInspections(ContractDTO contract) {
        status.setText("");
        results.getChildren().setAll(muted("Chargement..."));
        ApiService.getInstance().get("/inspections/contract/" + contract.getId(),
                new TypeReference<List<InspectionDTO>>() {}, list -> {
                    results.getChildren().clear();
                    if (list.isEmpty()) {
                        results.getChildren().add(muted("Aucune inspection pour ce contrat."));
                    }
                    for (InspectionDTO i : list) results.getChildren().add(card(i));
                }, err -> {
                    results.getChildren().clear();
                    status.setText(Ui.msg(err));
                });
    }

    private VBox card(InspectionDTO i) {
        Label type = Ui.badge(i.getType());
        Label date = muted(Ui.str(i.getCreatedAt()));
        HBox head = new HBox(12, type, date);
        head.setAlignment(javafx.geometry.Pos.CENTER_LEFT);

        String gps = (i.getGpsCoords() == null || i.getGpsCoords().isBlank()) ? "N/A" : i.getGpsCoords();
        Label info = new Label("Kilométrage : " + Ui.num(i.getMileage()) + " km   |   Carburant : "
                + Ui.num(i.getFuelLevel()) + " %   |   GPS : " + gps);

        VBox card = new VBox(10, head, info);
        card.getStyleClass().add("card");

        Label dTitle = new Label("Dégâts constatés");
        dTitle.getStyleClass().add("section-title");
        card.getChildren().add(dTitle);
        if (i.getDamages().isEmpty()) {
            card.getChildren().add(muted("Aucun dégât signalé."));
        } else {
            for (DamageDTO d : i.getDamages()) {
                String txt = "• " + Ui.str(d.getZone()) + (d.getZone() == null ? "" : " — ")
                        + Ui.str(d.getDescription())
                        + (d.getSeverity() == null ? "" : " [" + d.getSeverity() + "]");
                Label l = new Label(txt);
                l.setWrapText(true);
                card.getChildren().add(l);
                if (d.getPhotoPath() != null && !d.getPhotoPath().isBlank()) {
                    card.getChildren().add(image(d.getPhotoPath(), 180));
                }
            }
        }

        if (i.getNotes() != null && !i.getNotes().isBlank()) {
            Label n = new Label("Notes : " + i.getNotes());
            n.setWrapText(true);
            card.getChildren().add(n);
        }

        boolean hasAgent = i.getAgentSignaturePath() != null && !i.getAgentSignaturePath().isBlank();
        boolean hasClient = i.getClientSignaturePath() != null && !i.getClientSignaturePath().isBlank();
        if (hasAgent || hasClient) {
            Label sTitle = new Label("Signatures");
            sTitle.getStyleClass().add("section-title");
            FlowPane sigs = new FlowPane(10, 10);
            if (hasAgent) sigs.getChildren().add(labeled("Agent", i.getAgentSignaturePath()));
            if (hasClient) sigs.getChildren().add(labeled("Client", i.getClientSignaturePath()));
            card.getChildren().addAll(sTitle, sigs);
        }
        return card;
    }

    private VBox labeled(String caption, String path) {
        return new VBox(4, muted(caption), image(path, 200));
    }

    private Node image(String url, double width) {
        String abs = ApiService.absoluteUrl(url);
        ImageView iv = new ImageView();
        iv.setFitWidth(width);
        iv.setPreserveRatio(true);
        try {
            Image img = new Image(abs, true); // chargement asynchrone
            iv.setImage(img);
        } catch (Exception ignored) {
            return muted("Image invalide : " + url);
        }
        VBox frame = new VBox(iv);
        frame.getStyleClass().add("image-frame");
        frame.setMaxWidth(width + 8);
        return frame;
    }
}

