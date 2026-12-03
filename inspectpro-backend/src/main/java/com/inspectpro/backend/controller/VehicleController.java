package com.inspectpro.backend.controller;

import com.inspectpro.backend.model.Vehicle;
import com.inspectpro.backend.repository.VehicleRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/vehicles")
@CrossOrigin("*")
public class VehicleController {

    private final VehicleRepository vehicleRepository;

    public VehicleController(VehicleRepository vehicleRepository) {
        this.vehicleRepository = vehicleRepository;
    }

    @GetMapping
    public List<Vehicle> getAll() {
        return vehicleRepository.findAll();
    }

    @GetMapping("/available")
    public List<Vehicle> getAvailable() {
        return vehicleRepository.findByStatus(Vehicle.Status.AVAILABLE);
    }

    @PostMapping
    public Vehicle create(@RequestBody Vehicle vehicle) {
        vehicle.setId(null);
        return vehicleRepository.save(vehicle);
    }

    @PutMapping("/{id}")
    public ResponseEntity<Vehicle> update(@PathVariable Long id, @RequestBody Vehicle details) {
        return vehicleRepository.findById(id)
                .map(v -> {
                    v.setBrand(details.getBrand());
                    v.setModel(details.getModel());
                    v.setLicensePlate(details.getLicensePlate());
                    v.setMileage(details.getMileage());
                    v.setFuelLevel(details.getFuelLevel());
                    v.setStatus(details.getStatus());
                    return ResponseEntity.ok(vehicleRepository.save(v));
                })
                .orElse(ResponseEntity.notFound().build());
    }
}

