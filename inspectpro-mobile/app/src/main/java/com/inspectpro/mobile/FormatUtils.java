package com.inspectpro.mobile;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public final class FormatUtils {

    private static final Locale FR = Locale.FRANCE;

    private FormatUtils() {}

    /** Formate un entier avec séparateur d'espaces (ex: 42 500). */
    public static String formatInt(Integer value) {
        if (value == null) return "-";
        DecimalFormatSymbols sym = new DecimalFormatSymbols(FR);
        sym.setGroupingSeparator(' ');
        DecimalFormat df = new DecimalFormat("#,###", sym);
        return df.format(value);
    }

    /** Formate un montant en DH sans décimales inutiles (ex: 5 000 DH). */
    public static String formatMoney(Double value) {
        if (value == null) return "-";
        DecimalFormatSymbols sym = new DecimalFormatSymbols(FR);
        sym.setGroupingSeparator(' ');
        DecimalFormat df = new DecimalFormat("#,###.##", sym);
        return df.format(value) + " DH";
    }

    /** Convertit une date ISO (yyyy-MM-dd...) en "03 Déc" (fallback chaîne brute). */
    public static String formatShortDate(String raw) {
        Date d = parseIso(raw);
        if (d == null) return raw == null ? "-" : raw;
        String s = new SimpleDateFormat("dd MMM", FR).format(d).replace(".", "");
        return capitalizeMonth(s);
    }

    /** Convertit une date ISO (yyyy-MM-dd...) en "03 Décembre 2026" (fallback chaîne brute). */
    public static String formatLongDate(String raw) {
        Date d = parseIso(raw);
        if (d == null) return raw == null ? "-" : raw;
        String s = new SimpleDateFormat("dd MMMM yyyy", FR).format(d);
        return capitalizeMonth(s);
    }

    private static Date parseIso(String raw) {
        if (raw == null || raw.trim().isEmpty()) return null;
        String clean = raw.trim();
        if (clean.length() >= 10) clean = clean.substring(0, 10);
        try {
            return new SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(clean);
        } catch (Exception e) {
            return null;
        }
    }

    private static String capitalizeMonth(String s) {
        String[] parts = s.split(" ");
        if (parts.length >= 2 && !parts[1].isEmpty()) {
            parts[1] = parts[1].substring(0, 1).toUpperCase(FR) + parts[1].substring(1);
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < parts.length; i++) {
                if (i > 0) sb.append(' ');
                sb.append(parts[i]);
            }
            return sb.toString();
        }
        return s;
    }

    /** Libellé lisible d'une zone de dégât. */
    public static String formatZoneLabel(String zone) {
        if (zone == null) return "-";
        switch (zone) {
            case "AVANT_DROIT": return "Avant droit";
            case "AVANT_GAUCHE": return "Avant gauche";
            case "ARRIERE": return "Arrière";
            case "PARE_CHOC": return "Pare-choc";
            case "INTERIEUR": return "Intérieur";
            default: return zone;
        }
    }
}

