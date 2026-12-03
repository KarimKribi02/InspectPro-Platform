package com.inspectpro.desktop.ui;

import javafx.scene.control.Alert;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.layout.VBox;

public final class Ui {
    private Ui() {}

    public static Label badge(String status) {
        Label l = new Label(status == null ? "-" : status);
        l.getStyleClass().addAll("badge", badgeClass(status));
        return l;
    }

    public static String badgeClass(String status) {
        if (status == null) return "badge-neutral";
        return switch (status.toUpperCase()) {
            case "AVAILABLE" -> "badge-available";
            case "RENTED", "ACTIVE" -> "badge-rented";
            case "MAINTENANCE" -> "badge-maintenance";
            default -> "badge-neutral";
        };
    }

    public static <S> void statusColumn(TableColumn<S, String> col) {
        col.setCellFactory(c -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setGraphic(null);
                    setText(null);
                } else {
                    setGraphic(badge(item));
                    setText(null);
                }
            }
        });
    }

    public static VBox field(String label, javafx.scene.Node input) {
        Label l = new Label(label);
        l.getStyleClass().add("form-label");
        VBox box = new VBox(4, l, input);
        return box;
    }

    public static void error(String message) {
        Alert a = new Alert(Alert.AlertType.ERROR, message);
        a.setHeaderText("Erreur");
        a.showAndWait();
    }

    public static void info(String message) {
        Alert a = new Alert(Alert.AlertType.INFORMATION, message);
        a.setHeaderText(null);
        a.showAndWait();
    }

    public static String msg(Throwable t) {
        String m = t.getMessage();
        if (t instanceof java.net.ConnectException || (t.getCause() instanceof java.net.ConnectException)) {
            return "Impossible de joindre le serveur (http://localhost:8081).";
        }
        return m == null ? t.toString() : m;
    }

    public static String str(Object o) {
        return o == null ? "" : String.valueOf(o);
    }

    public static String num(Double d) {
        if (d == null) return "";
        return d == Math.rint(d) ? String.valueOf(d.longValue()) : String.valueOf(d);
    }
}

