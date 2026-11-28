package com.youcode.covoiturageapi.service;

import com.youcode.covoiturageapi.dto.ReservationRequestDto;
import com.youcode.covoiturageapi.dto.ReservationResponseDto;
import com.youcode.covoiturageapi.dto.TrajetResponseDto;
import com.youcode.covoiturageapi.entity.Trajet;

import java.util.List;

public interface ReservationService {
    // 1. Book seats (Scenarios 1, 3, 4, 6)
    ReservationResponseDto create(ReservationRequestDto requestDto);

    // 2. Find reservation by ID
    ReservationResponseDto findById(Long id);

    // 3. Passenger booking history
    List<ReservationResponseDto> findByPassagerId(Long passagerId);

    // 4. Passenger cancels booking (Scenarios 5, 10)
    void cancel(Long id, Long passagerId);

}