package com.inspectpro.backend.controller;

import com.inspectpro.backend.model.Contract;
import com.inspectpro.backend.model.Vehicle;
import com.inspectpro.backend.repository.ContractRepository;
import com.inspectpro.backend.repository.VehicleRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/contracts")
@CrossOrigin("*")
public class ContractController {

    private final ContractRepository contractRepository;
    private final VehicleRepository vehicleRepository;

    public ContractController(ContractRepository contractRepository, VehicleRepository vehicleRepository) {
        this.contractRepository = contractRepository;
        this.vehicleRepository = vehicleRepository;
    }

    @GetMapping
    public List<Contract> getAll() {
        return contractRepository.findAll();
    }

    @GetMapping("/pending")
    public List<Contract> getPending() {
        return contractRepository.findByStatusNot(Contract.ContractStatus.CLOSED);
    }

    @PostMapping
    public ResponseEntity<?> create(@RequestBody Contract contract) {
        if (contract.getVehicle() == null || contract.getVehicle().getId() == null) {
            return ResponseEntity.badRequest().body("vehicle.id is required");
        }
        Vehicle vehicle = vehicleRepository.findById(contract.getVehicle().getId()).orElse(null);
        if (vehicle == null) {
            return ResponseEntity.badRequest().body("Vehicle not found");
        }
        contract.setId(null);
        contract.setVehicle(vehicle);
        if (contract.getStatus() == null) {
            contract.setStatus(Contract.ContractStatus.RESERVED);
        }
        return ResponseEntity.ok(contractRepository.save(contract));
    }
}

