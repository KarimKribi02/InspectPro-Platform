package com.inspectpro.backend.service;

import com.inspectpro.backend.model.Contract;
import com.inspectpro.backend.model.Damage;
import com.inspectpro.backend.model.Inspection;
import com.inspectpro.backend.model.User;
import com.inspectpro.backend.model.Vehicle;
import com.inspectpro.backend.repository.InspectionRepository;
import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.Image;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.Rectangle;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Base64;
import java.util.List;
import java.util.Locale;

@Service
public class PdfReportService {

    private static final Color NAVY = new Color(0x0F, 0x17, 0x2A);
    private static final Color SLATE_DARK = new Color(0x1E, 0x29, 0x3B);
    private static final Color SLATE_MUTED = new Color(0x64, 0x74, 0x8B);
    private static final Color LIGHT_BG = new Color(0xF8, 0xFA, 0xFC);
    private static final Color BORDER_COLOR = new Color(0xCB, 0xD5, 0xE1);
    private static final Color SEVERITY_HIGH = new Color(0xB9, 0x1C, 0x1C);
    private static final Color SEVERITY_MEDIUM = new Color(0xB4, 0x53, 0x09);
    private static final Color SEVERITY_LOW = new Color(0x15, 0x80, 0x3D);

    private static final DateTimeFormatter DATE_TIME_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final InspectionRepository inspectionRepository;

    @Value("${file.upload-dir:uploads}")
    private String uploadDir;

    public PdfReportService(InspectionRepository inspectionRepository) {
        this.inspectionRepository = inspectionRepository;
    }

    @Transactional(readOnly = true)
    public byte[] generateInspectionPdf(Long inspectionId) {
        Inspection inspection = inspectionRepository.findById(inspectionId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Inspection introuvable : " + inspectionId));

        Contract contract = inspection.getContract();
        Vehicle vehicle = contract != null ? contract.getVehicle() : null;
        User agent = inspection.getAgent();
        List<Damage> damages = inspection.getDamages();

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Document document = new Document(PageSize.A4, 36, 36, 36, 36);

        try {
            PdfWriter.getInstance(document, out);
            document.open();

            addHeader(document, inspection, contract);
            addClientContractSection(document, contract);
            addVehicleSection(document, vehicle, inspection, agent);
            addDamagesSection(document, damages);
            addNotesSection(document, inspection);
            addSignaturesSection(document, inspection, agent, contract);

            document.close();
            return out.toByteArray();
        } catch (DocumentException e) {
            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR, "Erreur lors de la génération du PDF", e);
        }
    }

    private void addHeader(Document document, Inspection inspection, Contract contract) throws DocumentException {
        Font titleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 15, Color.WHITE);
        Font subtitleFont = FontFactory.getFont(FontFactory.HELVETICA, 10, new Color(0xCB, 0xD5, 0xE1));
        Font badgeFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10, Color.WHITE);

        PdfPTable headerTable = new PdfPTable(1);
        headerTable.setWidthPercentage(100);
        headerTable.setSpacingAfter(14);

        PdfPCell headerCell = new PdfPCell();
        headerCell.setBackgroundColor(NAVY);
        headerCell.setBorder(Rectangle.NO_BORDER);
        headerCell.setPaddingTop(16);
        headerCell.setPaddingBottom(16);
        headerCell.setPaddingLeft(18);
        headerCell.setPaddingRight(18);

        Paragraph title = new Paragraph("INSPECTPRO — PROCÈS-VERBAL D'ÉTAT DES LIEUX", titleFont);
        title.setSpacingAfter(6);
        headerCell.addElement(title);

        String typeLabel = inspection.getType() != null ? inspection.getType().name() : "N/A";
        String dossierNum = "Dossier N° INS-" + String.format("%04d", inspection.getId())
                + (contract != null && contract.getId() != null ? " / Contrat #" + contract.getId() : "");
        String dateStr = formatDate(inspection.getCreatedAt() != null ? inspection.getCreatedAt() : LocalDateTime.now());

        Paragraph meta = new Paragraph();
        meta.add(new Phrase("Type : " + typeLabel + "   |   ", badgeFont));
        meta.add(new Phrase(dossierNum + "   |   Date : " + dateStr, subtitleFont));
        headerCell.addElement(meta);

        headerTable.addCell(headerCell);
        document.add(headerTable);
    }

    private void addClientContractSection(Document document, Contract contract) throws DocumentException {
        addSectionTitle(document, "1. INFORMATIONS CLIENT & CONTRAT");

        PdfPTable table = new PdfPTable(4);
        table.setWidthPercentage(100);
        table.setWidths(new float[]{22f, 28f, 22f, 28f});
        table.setSpacingAfter(12);

        addKeyValueCells(table, "Client", contract != null ? safe(contract.getClientName()) : "N/A");
        addKeyValueCells(table, "CIN", contract != null ? safe(contract.getClientCin()) : "N/A");
        addKeyValueCells(table, "Téléphone", contract != null ? safe(contract.getClientPhone()) : "N/A");
        addKeyValueCells(table, "Statut contrat", contract != null && contract.getStatus() != null
                ? contract.getStatus().name() : "N/A");
        addKeyValueCells(table, "Date de début", contract != null ? formatDate(contract.getStartDate()) : "N/A");
        addKeyValueCells(table, "Date de fin", contract != null ? formatDate(contract.getEndDate()) : "N/A");
        addKeyValueCells(table, "Tarif / jour", contract != null ? formatMoney(contract.getDailyRate()) : "N/A");
        addKeyValueCells(table, "Caution", contract != null ? formatMoney(contract.getDeposit()) : "N/A");

        document.add(table);
    }

    private void addVehicleSection(Document document, Vehicle vehicle, Inspection inspection, User agent)
            throws DocumentException {
        addSectionTitle(document, "2. INFORMATIONS VÉHICULE & RELEVÉ");

        PdfPTable table = new PdfPTable(4);
        table.setWidthPercentage(100);
        table.setWidths(new float[]{22f, 28f, 22f, 28f});
        table.setSpacingAfter(12);

        addKeyValueCells(table, "Marque", vehicle != null ? safe(vehicle.getBrand()) : "N/A");
        addKeyValueCells(table, "Modèle", vehicle != null ? safe(vehicle.getModel()) : "N/A");
        addKeyValueCells(table, "Immatriculation", vehicle != null ? safe(vehicle.getLicensePlate()) : "N/A");
        addKeyValueCells(table, "Kilométrage relevé", inspection.getMileage() != null
                ? inspection.getMileage() + " km" : "N/A");
        addKeyValueCells(table, "Niveau carburant", inspection.getFuelLevel() != null
                ? inspection.getFuelLevel() + " %" : "N/A");
        addKeyValueCells(table, "Agent inspecteur", agent != null ? safe(agent.getFullName()) : "N/A");

        if (inspection.getGpsCoords() != null && !inspection.getGpsCoords().isBlank()) {
            addKeyValueCells(table, "Coordonnées GPS", inspection.getGpsCoords());
            addKeyValueCells(table, "Statut véhicule", vehicle != null && vehicle.getStatus() != null
                    ? vehicle.getStatus().name() : "N/A");
        }

        document.add(table);
    }

    private void addDamagesSection(Document document, List<Damage> damages) throws DocumentException {
        addSectionTitle(document, "3. DÉGÂTS CONSTATÉS");

        if (damages == null || damages.isEmpty()) {
            PdfPTable emptyTable = new PdfPTable(1);
            emptyTable.setWidthPercentage(100);
            emptyTable.setSpacingAfter(12);

            Font emptyFont = FontFactory.getFont(FontFactory.HELVETICA_OBLIQUE, 10, SLATE_MUTED);
            PdfPCell cell = new PdfPCell(new Phrase("Aucun dégât signalé", emptyFont));
            cell.setBackgroundColor(LIGHT_BG);
            cell.setBorderColor(BORDER_COLOR);
            cell.setPadding(10);
            cell.setHorizontalAlignment(Element.ALIGN_CENTER);
            emptyTable.addCell(cell);

            document.add(emptyTable);
            return;
        }

        PdfPTable table = new PdfPTable(4);
        table.setWidthPercentage(100);
        table.setWidths(new float[]{20f, 15f, 40f, 25f});
        table.setSpacingAfter(12);

        Font headerFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9, Color.WHITE);
        Font cellFont = FontFactory.getFont(FontFactory.HELVETICA, 9, SLATE_DARK);
        Font mutedFont = FontFactory.getFont(FontFactory.HELVETICA_OBLIQUE, 8, SLATE_MUTED);

        String[] headers = {"Zone", "Sévérité", "Description", "Photo"};
        for (String h : headers) {
            PdfPCell hCell = new PdfPCell(new Phrase(h, headerFont));
            hCell.setBackgroundColor(NAVY);
            hCell.setBorderColor(NAVY);
            hCell.setPadding(7);
            hCell.setHorizontalAlignment(Element.ALIGN_LEFT);
            table.addCell(hCell);
        }

        for (Damage damage : damages) {
            PdfPCell zoneCell = new PdfPCell(new Phrase(safe(damage.getZone()), cellFont));
            styleDataCell(zoneCell);
            table.addCell(zoneCell);

            String sevText = damage.getSeverity() != null ? damage.getSeverity().name() : "N/A";
            Font sevFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9, severityColor(damage.getSeverity()));
            PdfPCell sevCell = new PdfPCell(new Phrase(sevText, sevFont));
            styleDataCell(sevCell);
            sevCell.setHorizontalAlignment(Element.ALIGN_CENTER);
            table.addCell(sevCell);

            PdfPCell descCell = new PdfPCell(new Phrase(safe(damage.getDescription()), cellFont));
            styleDataCell(descCell);
            table.addCell(descCell);

            PdfPCell photoCell = new PdfPCell();
            styleDataCell(photoCell);
            photoCell.setHorizontalAlignment(Element.ALIGN_CENTER);
            photoCell.setVerticalAlignment(Element.ALIGN_MIDDLE);

            Image photo = loadImage(damage.getPhotoPath(), 90f, 65f);
            if (photo != null) {
                photo.setAlignment(Element.ALIGN_CENTER);
                photoCell.addElement(photo);
            } else {
                Paragraph noPhoto = new Paragraph("Aucune photo", mutedFont);
                noPhoto.setAlignment(Element.ALIGN_CENTER);
                photoCell.addElement(noPhoto);
            }
            table.addCell(photoCell);
        }

        document.add(table);
    }

    private void addNotesSection(Document document, Inspection inspection) throws DocumentException {
        addSectionTitle(document, "4. NOTES & OBSERVATIONS");

        PdfPTable table = new PdfPTable(1);
        table.setWidthPercentage(100);
        table.setSpacingAfter(14);

        String notes = (inspection.getNotes() != null && !inspection.getNotes().isBlank())
                ? inspection.getNotes()
                : "Aucune observation particulière.";
        Font notesFont = FontFactory.getFont(FontFactory.HELVETICA, 9.5f, SLATE_DARK);

        PdfPCell cell = new PdfPCell(new Phrase(notes, notesFont));
        cell.setBackgroundColor(LIGHT_BG);
        cell.setBorderColor(BORDER_COLOR);
        cell.setPadding(10);
        cell.setMinimumHeight(40f);
        table.addCell(cell);

        document.add(table);
    }

    private void addSignaturesSection(Document document, Inspection inspection, User agent, Contract contract)
            throws DocumentException {
        addSectionTitle(document, "5. VALIDATION & SIGNATURES");

        PdfPTable table = new PdfPTable(2);
        table.setWidthPercentage(100);
        table.setWidths(new float[]{50f, 50f});
        table.setSpacingBefore(4);

        String agentLabel = "Signature de l'Agent"
                + (agent != null && agent.getFullName() != null ? " (" + agent.getFullName() + ")" : "");
        String clientLabel = "Signature du Client"
                + (contract != null && contract.getClientName() != null ? " (" + contract.getClientName() + ")" : "");

        table.addCell(buildSignatureCell(agentLabel, inspection.getAgentSignaturePath()));
        table.addCell(buildSignatureCell(clientLabel, inspection.getClientSignaturePath()));

        document.add(table);
    }

    private PdfPCell buildSignatureCell(String title, String signaturePath) {
        Font labelFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9.5f, SLATE_DARK);
        Font mutedFont = FontFactory.getFont(FontFactory.HELVETICA_OBLIQUE, 8.5f, SLATE_MUTED);

        PdfPCell cell = new PdfPCell();
        cell.setBorderColor(BORDER_COLOR);
        cell.setBackgroundColor(Color.WHITE);
        cell.setPadding(10);
        cell.setMinimumHeight(105f);

        Paragraph heading = new Paragraph(title, labelFont);
        heading.setAlignment(Element.ALIGN_CENTER);
        heading.setSpacingAfter(8);
        cell.addElement(heading);

        Image sigImage = loadImage(signaturePath, 180f, 70f);
        if (sigImage != null) {
            sigImage.setAlignment(Element.ALIGN_CENTER);
            cell.addElement(sigImage);
        } else {
            Paragraph placeholder = new Paragraph("Signature non disponible", mutedFont);
            placeholder.setAlignment(Element.ALIGN_CENTER);
            placeholder.setSpacingBefore(20);
            cell.addElement(placeholder);
        }

        return cell;
    }

    private void addSectionTitle(Document document, String text) throws DocumentException {
        Font sectionFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10.5f, NAVY);
        Paragraph p = new Paragraph(text, sectionFont);
        p.setSpacingBefore(4);
        p.setSpacingAfter(6);
        document.add(p);
    }

    private void addKeyValueCells(PdfPTable table, String key, String value) {
        Font keyFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9, SLATE_MUTED);
        Font valFont = FontFactory.getFont(FontFactory.HELVETICA, 9.5f, SLATE_DARK);

        PdfPCell keyCell = new PdfPCell(new Phrase(key, keyFont));
        keyCell.setBackgroundColor(LIGHT_BG);
        keyCell.setBorderColor(BORDER_COLOR);
        keyCell.setPadding(6);
        table.addCell(keyCell);

        PdfPCell valCell = new PdfPCell(new Phrase(value, valFont));
        valCell.setBackgroundColor(Color.WHITE);
        valCell.setBorderColor(BORDER_COLOR);
        valCell.setPadding(6);
        table.addCell(valCell);
    }

    private void styleDataCell(PdfPCell cell) {
        cell.setBorderColor(BORDER_COLOR);
        cell.setPadding(6);
        cell.setVerticalAlignment(Element.ALIGN_MIDDLE);
    }

    private Color severityColor(Damage.Severity severity) {
        if (severity == null) {
            return SLATE_DARK;
        }
        return switch (severity) {
            case HIGH -> SEVERITY_HIGH;
            case MEDIUM -> SEVERITY_MEDIUM;
            case LOW -> SEVERITY_LOW;
        };
    }

    private Image loadImage(String storedPath, float maxWidth, float maxHeight) {
        byte[] bytes = resolveImageBytes(storedPath);
        if (bytes == null || bytes.length == 0) {
            return null;
        }
        try {
            Image img = Image.getInstance(bytes);
            img.scaleToFit(maxWidth, maxHeight);
            return img;
        } catch (Exception e) {
            return null;
        }
    }

    private byte[] resolveImageBytes(String storedPath) {
        if (storedPath == null || storedPath.isBlank()) {
            return null;
        }

        String trimmed = storedPath.trim();

        if (trimmed.startsWith("data:image")) {
            int commaIdx = trimmed.indexOf(',');
            if (commaIdx > 0) {
                try {
                    return Base64.getDecoder().decode(trimmed.substring(commaIdx + 1));
                } catch (IllegalArgumentException e) {
                    return null;
                }
            }
            return null;
        }

        String relative = trimmed.replace("\\", "/");
        int uploadsIdx = relative.indexOf("/uploads/");
        if (uploadsIdx >= 0) {
            relative = relative.substring(uploadsIdx + "/uploads/".length());
        } else if (relative.startsWith("uploads/")) {
            relative = relative.substring("uploads/".length());
        } else if (relative.startsWith("/")) {
            relative = relative.substring(1);
        }

        Path baseDir = Paths.get(uploadDir).toAbsolutePath().normalize();
        Path resolved = baseDir.resolve(relative).normalize();

        if (resolved.startsWith(baseDir) && Files.isRegularFile(resolved)) {
            try {
                return Files.readAllBytes(resolved);
            } catch (IOException e) {
                return null;
            }
        }

        Path directPath = Paths.get(trimmed).toAbsolutePath().normalize();
        if (Files.isRegularFile(directPath)) {
            try {
                return Files.readAllBytes(directPath);
            } catch (IOException e) {
                return null;
            }
        }

        return null;
    }

    private String formatDate(LocalDateTime dateTime) {
        return dateTime != null ? dateTime.format(DATE_TIME_FMT) : "N/A";
    }

    private String formatMoney(Double amount) {
        return amount != null ? String.format(Locale.FRANCE, "%.2f MAD", amount) : "N/A";
    }

    private String safe(String value) {
        return (value != null && !value.isBlank()) ? value : "N/A";
    }
}

