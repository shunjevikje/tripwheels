package com.tripwheels.repositories;

import com.tripwheels.entities.Vehicle;
import com.tripwheels.entities.VehicleType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface  VehicleRepository extends JpaRepository<Vehicle, Long> {

    List<Vehicle> findByType(VehicleType type);
    List<Vehicle> findByTypeAndSeatsGreaterThanEqual(VehicleType type, int seats);

    long countByType(VehicleType type);
}
