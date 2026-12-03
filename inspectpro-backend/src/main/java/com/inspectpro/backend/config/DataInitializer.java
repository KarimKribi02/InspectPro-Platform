package com.inspectpro.backend.config;

import com.inspectpro.backend.model.Contract;
import com.inspectpro.backend.model.User;
import com.inspectpro.backend.model.Vehicle;
import com.inspectpro.backend.repository.ContractRepository;
import com.inspectpro.backend.repository.UserRepository;
import com.inspectpro.backend.repository.VehicleRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;

@Component
public class DataInitializer implements CommandLineRunner {

    private final UserRepository userRepository;
    private final VehicleRepository vehicleRepository;
    private final ContractRepository contractRepository;

    public DataInitializer(UserRepository userRepository,
                           VehicleRepository vehicleRepository,
                           ContractRepository contractRepository) {
        this.userRepository = userRepository;
        this.vehicleRepository = vehicleRepository;
        this.contractRepository = contractRepository;
    }

    @Override
    public void run(String... args) {
        if (userRepository.count() > 0) {
            return;
        }

        User admin = new User(null, "Karim Admin", "admin@inspectpro.ma", "123456", User.Role.ADMIN);
        User agent = new User(null, "Youssef Agent", "agent@inspectpro.ma", "123456", User.Role.AGENT);
        userRepository.saveAll(List.of(admin, agent));

        Vehicle tucson = new Vehicle(null, "Hyundai", "Tucson 2024", "12345-A-26", 42500, 85, Vehicle.Status.AVAILABLE);
        Vehicle duster = new Vehicle(null, "Dacia", "Duster", "67890-B-26", 61200, 60, Vehicle.Status.RENTED);
        Vehicle clio = new Vehicle(null, "Renault", "Clio 5", "11223-D-26", 29000, 90, Vehicle.Status.AVAILABLE);
        vehicleRepository.saveAll(List.of(tucson, duster, clio));

        LocalDateTime now = LocalDateTime.now();

        Contract reserved = new Contract(null, "Salma Benali", "BK482910", "+212661234567",
                now.plusDays(1), now.plusDays(6), 550.0, 3000.0,
                Contract.ContractStatus.RESERVED, tucson);

        Contract active = new Contract(null, "Mehdi El Amrani", "EE731542", "+212662987654",
                now.minusDays(2), now.plusDays(3), 400.0, 2500.0,
                Contract.ContractStatus.ACTIVE, duster);

        contractRepository.saveAll(List.of(reserved, active));
    }
}
