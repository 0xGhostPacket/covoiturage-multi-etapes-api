package com.youcode.covoiturageapi.repository;

import com.youcode.covoiturageapi.entity.Reservation;
import com.youcode.covoiturageapi.enums.StatutReservation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ReservationRepository extends JpaRepository<Reservation, Long> {

    // 1. Sum of all confirmed seats booked on a trip
    @Query("SELECT COALESCE(SUM(r.nombrePlaces), 0) FROM Reservation r " +
            "WHERE r.trajet.id = :trajetId AND r.statut = :statut")
    Integer countReservedSeats(
            @Param("trajetId") Long trajetId,
            @Param("statut") StatutReservation statut
    );

    // 2. Check if passenger already has a confirmed reservation on this trip
    boolean existsByPassagerIdAndTrajetIdAndStatut(Long passagerId, Long trajetId, StatutReservation statut
    );

    // 3. Find all reservations of a specific passenger (Booking history)
    List<Reservation> findByPassagerId(Long passagerId);

    // 4. Find all confirmed reservations of a trip (For Scenario 11 cancellation!)
    List<Reservation> findByTrajetIdAndStatut(Long trajetId, StatutReservation statut);
}