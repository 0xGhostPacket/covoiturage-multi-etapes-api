package com.youcode.covoiturageapi.controller;

import com.youcode.covoiturageapi.dto.PointArretRequestDto;
import com.youcode.covoiturageapi.dto.TrajetRequestDto;
import com.youcode.covoiturageapi.dto.TrajetResponseDto;
import com.youcode.covoiturageapi.enums.StatutTrajet;
import com.youcode.covoiturageapi.service.TrajetService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TrajetControllerTest {

    @Mock
    private TrajetService trajetService;

    @InjectMocks
    private TrajetController trajetController;

    private TrajetRequestDto requestDto;
    private TrajetResponseDto responseDto;

    @BeforeEach
    void setUp() {
        requestDto = new TrajetRequestDto(
                1L, 10L, LocalDateTime.now().plusDays(2), 3,
                List.of(
                        new PointArretRequestDto("Rabat", 0, LocalTime.of(17, 0), BigDecimal.ZERO),
                        new PointArretRequestDto("Marrakech", 1, LocalTime.of(21, 30), BigDecimal.valueOf(120))
                )
        );
        responseDto = new TrajetResponseDto(
                100L, 1L, 10L, "Rabat", "Marrakech", LocalDateTime.now().plusDays(2), 3, 3, StatutTrajet.PUBLIE, List.of()
        );
    }

    @Test
    @DisplayName("Should return 201 CREATED when publishing a trip")
    void create_ShouldReturn201() {
        when(trajetService.create(requestDto)).thenReturn(responseDto);

        ResponseEntity<TrajetResponseDto> response = trajetController.create(requestDto);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(response.getBody()).isEqualTo(responseDto);
        verify(trajetService).create(requestDto);
    }

    @Test
    @DisplayName("Should return 200 OK when getting trip by ID")
    void findById_ShouldReturn200() {
        when(trajetService.findById(100L)).thenReturn(responseDto);

        ResponseEntity<TrajetResponseDto> response = trajetController.findById(100L);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isEqualTo(responseDto);
    }

    @Test
    @DisplayName("Should return 200 OK when getting all trips")
    void findAll_ShouldReturn200() {
        when(trajetService.findAll()).thenReturn(List.of(responseDto));

        ResponseEntity<List<TrajetResponseDto>> response = trajetController.findAll();

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).hasSize(1);
    }

    @Test
    @DisplayName("Should return 200 OK when terminating trip")
    void terminer_ShouldReturn200() {
        when(trajetService.terminer(100L)).thenReturn(responseDto);

        ResponseEntity<TrajetResponseDto> response = trajetController.terminer(100L);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isEqualTo(responseDto);
    }

    @Test
    @DisplayName("Should return 200 OK when cancelling trip")
    void annuler_ShouldReturn200() {
        when(trajetService.annuler(100L)).thenReturn(responseDto);

        ResponseEntity<TrajetResponseDto> response = trajetController.annuler(100L);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isEqualTo(responseDto);
    }

    @Test
    @DisplayName("Should return 200 OK with paged search results")
    void search_ShouldReturn200() {
        LocalDate date = LocalDate.now().plusDays(2);
        Pageable pageable = PageRequest.of(0, 10);
        Page<TrajetResponseDto> page = new PageImpl<>(List.of(responseDto), pageable, 1);

        when(trajetService.search("Rabat", "Marrakech", date, pageable)).thenReturn(page);

        ResponseEntity<Page<TrajetResponseDto>> response = trajetController.search("Rabat", "Marrakech", date, pageable);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getContent()).hasSize(1);
    }
}
