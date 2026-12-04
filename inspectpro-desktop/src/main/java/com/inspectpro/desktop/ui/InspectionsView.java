package com.inspectpro.desktop.ui;

import com.fasterxml.jackson.core.type.TypeReference;
import com.inspectpro.desktop.model.ContractDTO;
import com.inspectpro.desktop.model.DamageDTO;
import com.inspectpro.desktop.model.InspectionDTO;
import com.inspectpro.desktop.service.ApiService;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.awt.Desktop;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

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
                        return;
                    }
                    InspectionDTO checkIn = list.stream()
                            .filter(i -> "CHECK_IN".equalsIgnoreCase(i.getType()))
                            .findFirst().orElse(null);
                    InspectionDTO checkOut = list.stream()
                            .filter(i -> "CHECK_OUT".equalsIgnoreCase(i.getType()))
                            .findFirst().orElse(null);
                    if (checkIn != null && checkOut != null) {
                        results.getChildren().add(buildAuditPanel(checkIn, checkOut));
                    } else if (checkIn != null) {
                        results.getChildren().add(buildWaitingBanner());
                    }
                    for (InspectionDTO i : list) results.getChildren().add(card(i));
                }, err -> {
                    results.getChildren().clear();
                    status.setText(Ui.msg(err));
                });
    }

    private Node buildWaitingBanner() {
        Label msg = new Label("En attente du Check-out (retour véhicule) pour lancer la comparaison automatique.");
        msg.getStyleClass().add("muted");
        msg.setWrapText(true);
        HBox banner = new HBox(msg);
        banner.getStyleClass().add("audit-info-banner");
        return banner;
    }

    private VBox buildAuditPanel(InspectionDTO checkIn, InspectionDTO checkOut) {
        Label title = new Label("Audit & Comparaison Départ / Retour");
        title.getStyleClass().add("section-title");

        // 1. Distance parcourue
        boolean mileageAnomaly = false;
        HBox mileageRow = new HBox(10);
        mileageRow.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
        if (checkIn.getMileage() != null && checkOut.getMileage() != null) {
            double diffKm = checkOut.getMileage() - checkIn.getMileage();
            String deltaText = diffKm >= 0
                    ? "(+" + Ui.num(diffKm) + " km parcourus)"
                    : "(" + Ui.num(diffKm) + " km)";
            Label kmLabel = new Label("1. Distance parcourue : Départ : " + Ui.num(checkIn.getMileage())
                    + " km  →  Retour : " + Ui.num(checkOut.getMileage()) + " km  " + deltaText);
            kmLabel.setWrapText(true);
            mileageRow.getChildren().add(kmLabel);
            if (diffKm < 0) {
                mileageAnomaly = true;
                Label alert = new Label("⚠️ Anomalie compteur kilométrique");
                alert.getStyleClass().addAll("badge", "badge-maintenance");
                mileageRow.getChildren().add(alert);
            }
        } else {
            mileageRow.getChildren().add(muted("1. Distance parcourue : données kilométriques incomplètes."));
        }

        // 2. Écart de Carburant
        boolean fuelShortage = false;
        HBox fuelRow = new HBox(10);
        fuelRow.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
        if (checkIn.getFuelLevel() != null && checkOut.getFuelLevel() != null) {
            double inFuel = checkIn.getFuelLevel();
            double outFuel = checkOut.getFuelLevel();
            Label fuelLabel = new Label("2. Écart de carburant : Départ : " + Ui.num(inFuel)
                    + "%  →  Retour : " + Ui.num(outFuel) + "%");
            fuelRow.getChildren().add(fuelLabel);
            if (outFuel < inFuel) {
                fuelShortage = true;
                Label badge = new Label("Manque carburant : -" + Ui.num(inFuel - outFuel) + "%");
                badge.getStyleClass().add("audit-badge-warning");
                fuelRow.getChildren().add(badge);
            } else {
                Label badge = new Label("Niveau carburant conforme");
                badge.getStyleClass().addAll("badge", "badge-available");
                fuelRow.getChildren().add(badge);
            }
        } else {
            fuelRow.getChildren().add(muted("2. Écart de carburant : données carburant incomplètes."));
        }

        // 3. Détection des Nouveaux Dégâts (Litiges)
        Set<String> checkInDamageKeys = checkIn.getDamages().stream()
                .map(InspectionsView::damageKey)
                .collect(Collectors.toSet());
        List<DamageDTO> newDamages = checkOut.getDamages().stream()
                .filter(d -> !checkInDamageKeys.contains(damageKey(d)))
                .toList();

        VBox damagesBox = new VBox(6);
        if (!newDamages.isEmpty()) {
            damagesBox.getStyleClass().add("audit-alert-danger");
            Label alertTitle = new Label("⚠️ LITIGE DÉTECTÉ — Retenue sur caution recommandée");
            alertTitle.getStyleClass().add("audit-alert-danger-title");
            alertTitle.setWrapText(true);
            Label sub = new Label("Nouveaux dégâts constatés au retour (" + newDamages.size() + ") :");
            sub.getStyleClass().add("form-label");
            damagesBox.getChildren().addAll(alertTitle, sub);
            for (DamageDTO d : newDamages) {
                String zone = d.getZone() == null || d.getZone().isBlank() ? "Zone non précisée" : d.getZone();
                String sev = d.getSeverity() == null || d.getSeverity().isBlank() ? "" : " [" + d.getSeverity() + "]";
                String desc = d.getDescription() == null ? "" : d.getDescription();
                Label item = new Label("• " + zone + sev + (desc.isBlank() ? "" : " — " + desc));
                item.setWrapText(true);
                damagesBox.getChildren().add(item);
            }
        } else {
            damagesBox.getStyleClass().add("audit-alert-success");
            Label okTitle = new Label("✅ Aucun nouveau dégât constaté au retour");
            okTitle.getStyleClass().add("audit-alert-success-title");
            damagesBox.getChildren().add(okTitle);
        }

        boolean hasAnomalies = mileageAnomaly || fuelShortage || !newDamages.isEmpty();
        VBox panel = new VBox(12, title, mileageRow, fuelRow, damagesBox);
        panel.getStyleClass().addAll("audit-card", hasAnomalies ? "audit-card-danger" : "audit-card-ok");
        return panel;
    }

    private static String damageKey(DamageDTO d) {
        String zone = d.getZone() == null ? "" : d.getZone().trim().toLowerCase();
        String desc = d.getDescription() == null ? "" : d.getDescription().trim().toLowerCase();
        return zone + "||" + desc;
    }

    private VBox card(InspectionDTO i) {
        Label type = Ui.badge(i.getType());
        Label date = muted(Ui.str(i.getCreatedAt()));
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button pdfBtn = new Button("📄 Télécharger / Ouvrir Constat PDF");
        pdfBtn.getStyleClass().add("primary-button");
        pdfBtn.setOnAction(e -> openInspectionPdf(i, pdfBtn));

        HBox head = new HBox(12, type, date, spacer, pdfBtn);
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

    private void openInspectionPdf(InspectionDTO inspection, Button pdfBtn) {
        if (inspection.getId() == null) {
            Ui.error("Identifiant d'inspection manquant.");
            return;
        }
        pdfBtn.setDisable(true);
        pdfBtn.setText("Téléchargement...");
        ApiService.getInstance().downloadInspectionPdf(inspection.getId())
                .thenAccept(path -> {
                    try {
                        if (!Desktop.isDesktopSupported() || !Desktop.getDesktop().isSupported(Desktop.Action.OPEN)) {
                            throw new UnsupportedOperationException(
                                    "Ouverture automatique non supportée. Fichier enregistré : " + path);
                        }
                        Desktop.getDesktop().open(path.toFile());
                    } catch (Exception ex) {
                        throw new RuntimeException(ex);
                    }
                })
                .whenComplete((ignored, err) -> Platform.runLater(() -> {
                    pdfBtn.setDisable(false);
                    pdfBtn.setText("📄 Télécharger / Ouvrir Constat PDF");
                    if (err != null) {
                        Throwable cause = err.getCause() != null ? err.getCause() : err;
                        Ui.error(Ui.msg(cause));
                    }
                }));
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

