package com.youcode.covoiturageapi.controller;

import com.youcode.covoiturageapi.dto.ReservationRequestDto;
import com.youcode.covoiturageapi.dto.ReservationResponseDto;
import com.youcode.covoiturageapi.service.ReservationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/reservations")
@RequiredArgsConstructor
public class ReservationController {

    private final ReservationService reservationService;

    // 1. Create reservation (POST -> 201 Created) - Scenarios 1, 3, 4, 6
    @PostMapping
    public ResponseEntity<ReservationResponseDto> create(@Valid @RequestBody ReservationRequestDto requestDto) {
        ReservationResponseDto response = reservationService.create(requestDto);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    // 2. Find reservation by ID (GET -> 200 OK)
    @GetMapping("/{id}")
    public ResponseEntity<ReservationResponseDto> findById(@PathVariable Long id) {
        return ResponseEntity.ok(reservationService.findById(id));
    }

    // 3. Find booking history of a passenger (GET /api/v1/reservations/passager/{passagerId} -> 200 OK)
    @GetMapping("/passager/{passagerId}")
    public ResponseEntity<List<ReservationResponseDto>> findByPassagerId(@PathVariable Long passagerId) {
        return ResponseEntity.ok(reservationService.findByPassagerId(passagerId));
    }

    // 4. Cancel reservation (DELETE /api/v1/reservations/{id}?passagerId=... -> 204 No Content) - Scenarios 5, 10
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> cancel(@PathVariable Long id, @RequestParam Long passagerId) {
        reservationService.cancel(id, passagerId);
        return ResponseEntity.noContent().build();
    }
}