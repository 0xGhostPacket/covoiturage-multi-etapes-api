package com.youcode.covoiturageapi.dto;

import com.youcode.covoiturageapi.enums.StatutReservation;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record ReservationResponseDto(
        Long id,
        Long passagerId,
        Long trajetId,
        Long pointMonteeId,
        String villeMontee,
        Long pointDescenteId,
        String villeDescente,
        Integer nombrePlaces,
        BigDecimal montantTotal,
        LocalDateTime dateReservation,
        StatutReservation statut
) {}