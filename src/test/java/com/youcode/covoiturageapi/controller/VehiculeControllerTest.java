package com.youcode.covoiturageapi.controller;

import com.youcode.covoiturageapi.dto.VehiculeRequestDto;
import com.youcode.covoiturageapi.dto.VehiculeResponseDto;
import com.youcode.covoiturageapi.service.VehiculeService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class VehiculeControllerTest {

    @Mock
    private VehiculeService vehiculeService;

    @InjectMocks
    private VehiculeController vehiculeController;

    private VehiculeRequestDto requestDto;
    private VehiculeResponseDto responseDto;

    @BeforeEach
    void setUp() {
        requestDto = new VehiculeRequestDto(1L, "Dacia", "Logan", "12345-A-1", 4, "Gris");
        responseDto = new VehiculeResponseDto(10L, "Dacia", "Logan", "12345-A-1", "Gris", 4, 1L);
    }

    @Test
    @DisplayName("Should return 201 CREATED when creating a vehicle")
    void create_ShouldReturn201() {
        when(vehiculeService.create(requestDto)).thenReturn(responseDto);

        ResponseEntity<VehiculeResponseDto> response = vehiculeController.create(requestDto);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(response.getBody()).isEqualTo(responseDto);
        verify(vehiculeService).create(requestDto);
    }

    @Test
    @DisplayName("Should return 200 OK when finding vehicle by ID")
    void findById_ShouldReturn200() {
        when(vehiculeService.findById(10L)).thenReturn(responseDto);

        ResponseEntity<VehiculeResponseDto> response = vehiculeController.findById(10L);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isEqualTo(responseDto);
    }

    @Test
    @DisplayName("Should return 200 OK when finding vehicles by driver ID")
    void findByConducteurId_ShouldReturn200() {
        when(vehiculeService.findByConducteurId(1L)).thenReturn(List.of(responseDto));

        ResponseEntity<List<VehiculeResponseDto>> response = vehiculeController.findByConducteurId(1L);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).hasSize(1);
    }

    @Test
    @DisplayName("Should return 200 OK when updating vehicle")
    void update_ShouldReturn200() {
        when(vehiculeService.update(10L, requestDto)).thenReturn(responseDto);

        ResponseEntity<VehiculeResponseDto> response = vehiculeController.update(10L, requestDto);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isEqualTo(responseDto);
    }

    @Test
    @DisplayName("Should return 204 NO_CONTENT when deleting vehicle")
    void delete_ShouldReturn204() {
        ResponseEntity<Void> response = vehiculeController.delete(10L);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
        verify(vehiculeService).delete(10L);
    }
}
