package com.inspectpro.backend.controller;

import com.inspectpro.backend.model.Contract;
import com.inspectpro.backend.model.Damage;
import com.inspectpro.backend.model.Inspection;
import com.inspectpro.backend.model.User;
import com.inspectpro.backend.model.Vehicle;
import com.inspectpro.backend.repository.ContractRepository;
import com.inspectpro.backend.repository.InspectionRepository;
import com.inspectpro.backend.repository.UserRepository;
import com.inspectpro.backend.repository.VehicleRepository;
import com.inspectpro.backend.service.PdfReportService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/inspections")
@CrossOrigin("*")
public class InspectionController {

    private final InspectionRepository inspectionRepository;
    private final ContractRepository contractRepository;
    private final VehicleRepository vehicleRepository;
    private final UserRepository userRepository;
    private final PdfReportService pdfReportService;

    public InspectionController(InspectionRepository inspectionRepository,
                                ContractRepository contractRepository,
                                VehicleRepository vehicleRepository,
                                UserRepository userRepository,
                                PdfReportService pdfReportService) {
        this.inspectionRepository = inspectionRepository;
        this.contractRepository = contractRepository;
        this.vehicleRepository = vehicleRepository;
        this.userRepository = userRepository;
        this.pdfReportService = pdfReportService;
    }

    @Value("${file.upload-dir:uploads}")
    private String uploadDir;

    @GetMapping("/contract/{contractId}")
    @Transactional(readOnly = true)
    public List<Inspection> getByContract(@PathVariable Long contractId) {
        return inspectionRepository.findByContractId(contractId);
    }

    @GetMapping("/{id}/pdf")
    public ResponseEntity<byte[]> downloadPdf(@PathVariable Long id) {
        byte[] pdfBytes = pdfReportService.generateInspectionPdf(id);
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_PDF);
        headers.setContentDisposition(
                ContentDisposition.inline()
                        .filename("constat-inspection-" + id + ".pdf")
                        .build()
        );
        return ResponseEntity.ok()
                .headers(headers)
                .body(pdfBytes);
    }

    @PostMapping
    @Transactional
    public ResponseEntity<?> create(@RequestBody Inspection inspection) {
        if (inspection.getContract() == null || inspection.getContract().getId() == null) {
            return ResponseEntity.badRequest().body("contract.id is required");
        }
        Contract contract = contractRepository.findById(inspection.getContract().getId()).orElse(null);
        if (contract == null) {
            return ResponseEntity.badRequest().body("Contract not found");
        }
        inspection.setId(null);
        inspection.setContract(contract);

        if (inspection.getAgent() != null && inspection.getAgent().getId() != null) {
            User agent = userRepository.findById(inspection.getAgent().getId()).orElse(null);
            inspection.setAgent(agent);
        } else {
            inspection.setAgent(null);
        }

        if (inspection.getDamages() != null) {
            for (Damage d : inspection.getDamages()) {
                d.setId(null);
                d.setInspection(inspection);
            }
        }

        Vehicle vehicle = contract.getVehicle();
        if (inspection.getMileage() != null) {
            vehicle.setMileage(inspection.getMileage());
        }
        if (inspection.getFuelLevel() != null) {
            vehicle.setFuelLevel(inspection.getFuelLevel());
        }

        if (inspection.getType() == Inspection.InspectionType.CHECK_IN) {
            contract.setStatus(Contract.ContractStatus.ACTIVE);
            vehicle.setStatus(Vehicle.Status.RENTED);
        } else if (inspection.getType() == Inspection.InspectionType.CHECK_OUT) {
            contract.setStatus(Contract.ContractStatus.CLOSED);
            vehicle.setStatus(Vehicle.Status.AVAILABLE);
        }

        vehicleRepository.save(vehicle);
        contractRepository.save(contract);
        return ResponseEntity.ok(inspectionRepository.save(inspection));
    }

    @PostMapping("/upload")
    public ResponseEntity<?> upload(@RequestParam("file") MultipartFile file) {
        if (file.isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("error", "File is empty"));
        }
        try {
            Path dir = Paths.get(uploadDir).toAbsolutePath().normalize();
            Files.createDirectories(dir);

            String original = file.getOriginalFilename();
            String ext = "";
            if (original != null && original.lastIndexOf('.') >= 0) {
                ext = original.substring(original.lastIndexOf('.'));
            }
            String filename = UUID.randomUUID() + ext;
            Files.copy(file.getInputStream(), dir.resolve(filename), StandardCopyOption.REPLACE_EXISTING);

            return ResponseEntity.ok(Map.of("url", "/uploads/" + filename));
        } catch (IOException e) {
            return ResponseEntity.internalServerError().body(Map.of("error", "Upload failed"));
        }
    }
}

