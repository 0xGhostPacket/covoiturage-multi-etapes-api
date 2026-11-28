package com.youcode.covoiturageapi.controller;

import com.youcode.covoiturageapi.dto.ReservationRequestDto;
import com.youcode.covoiturageapi.dto.ReservationResponseDto;
import com.youcode.covoiturageapi.enums.StatutReservation;
import com.youcode.covoiturageapi.service.ReservationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReservationControllerTest {

    @Mock
    private ReservationService reservationService;

    @InjectMocks
    private ReservationController reservationController;

    private ReservationRequestDto requestDto;
    private ReservationResponseDto responseDto;

    @BeforeEach
    void setUp() {
        requestDto = new ReservationRequestDto(10L, 100L, 1L, 4L, 1);
        responseDto = new ReservationResponseDto(
                500L, 10L, 100L, 1L, "Rabat", 4L, "Marrakech", 1,
                BigDecimal.valueOf(120), LocalDateTime.now(), StatutReservation.CONFIRMEE
        );
    }

    @Test
    @DisplayName("Should return 201 CREATED when creating reservation")
    void create_ShouldReturn201() {
        when(reservationService.create(requestDto)).thenReturn(responseDto);

        ResponseEntity<ReservationResponseDto> response = reservationController.create(requestDto);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(response.getBody()).isEqualTo(responseDto);
        verify(reservationService).create(requestDto);
    }

    @Test
    @DisplayName("Should return 200 OK when getting reservation by ID")
    void findById_ShouldReturn200() {
        when(reservationService.findById(500L)).thenReturn(responseDto);

        ResponseEntity<ReservationResponseDto> response = reservationController.findById(500L);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isEqualTo(responseDto);
    }

    @Test
    @DisplayName("Should return 200 OK when getting reservations by passenger ID")
    void findByPassagerId_ShouldReturn200() {
        when(reservationService.findByPassagerId(10L)).thenReturn(List.of(responseDto));

        ResponseEntity<List<ReservationResponseDto>> response = reservationController.findByPassagerId(10L);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).hasSize(1);
    }

    @Test
    @DisplayName("Should return 204 NO_CONTENT when cancelling reservation")
    void cancel_ShouldReturn204() {
        ResponseEntity<Void> response = reservationController.cancel(500L, 10L);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
        verify(reservationService).cancel(500L, 10L);
    }
}
