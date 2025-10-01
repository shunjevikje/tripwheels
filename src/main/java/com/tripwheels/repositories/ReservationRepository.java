package com.tripwheels.repositories;


import com.tripwheels.entities.Reservation;
import com.tripwheels.entities.VehicleType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface ReservationRepository extends JpaRepository<Reservation, Long> {



    @Query("""
        SELECT CASE WHEN COUNT(r) > 0 THEN true ELSE false END
        FROM Reservation r
        WHERE r.vehicle.id = :vehicleId
          AND r.pickUpAt < :dropOffAt
          AND r.dropOffAt > :pickUpAt
    """)
    boolean existsOverlappingReservations(@Param("vehicleId") Long vehicleId,
                                          @Param("pickUpAt") LocalDateTime pickUpAt,
                                          @Param("dropOffAt") LocalDateTime dropOffAt);

    List<Reservation> findByUserIdOrderByPickUpAtDesc(Long userId);

    @Query("""
        select r from Reservation r
        where r.vehicle.id = :vehicleId
          and r.pickUpAt < :dropoffAt
          and r.dropOffAt > :pickupAt
    """)
    List<Reservation> findOverlapping(Long vehicleId,
                                      LocalDateTime pickupAt,
                                      LocalDateTime dropoffAt);

    long countByUserId(Long userId);
    @Query("""
        SELECT COUNT(r)
        FROM Reservation r
        WHERE r.vehicle.type = :type
          AND r.pickUpAt < :dropOffAt
          AND r.dropOffAt > :pickUpAt
    """)
    long countActiveByTypeAndPeriod(@Param("type") VehicleType type,
                                    @Param("pickUpAt") LocalDateTime pickUpAt,
                                    @Param("dropOffAt") LocalDateTime dropOffAt);

    @Query("""
        select r from Reservation r
        where r.vehicle.id = :vehicleId
          and r.pickUpAt >= :now
        order by r.pickUpAt asc
    """)
    List<Reservation> findUpcomingByVehicle(@Param("vehicleId") Long vehicleId,
                                            @Param("now") LocalDateTime now);
}
