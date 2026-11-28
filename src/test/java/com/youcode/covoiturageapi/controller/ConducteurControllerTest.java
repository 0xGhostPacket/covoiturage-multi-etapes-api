package com.youcode.covoiturageapi.controller;

import com.youcode.covoiturageapi.dto.ConducteurRequestDto;
import com.youcode.covoiturageapi.dto.ConducteurResponseDto;
import com.youcode.covoiturageapi.service.ConducteurService;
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
class ConducteurControllerTest {

    @Mock
    private ConducteurService conducteurService;

    @InjectMocks
    private ConducteurController conducteurController;

    private ConducteurRequestDto requestDto;
    private ConducteurResponseDto responseDto;

    @BeforeEach
    void setUp() {
        requestDto = new ConducteurRequestDto("Alami", "Hamid", "hamid@example.com", "0611111111", "PERMIS-123");
        responseDto = new ConducteurResponseDto(1L, "Alami", "Hamid", "hamid@example.com", "0611111111", "PERMIS-123");
    }

    @Test
    @DisplayName("Should return 201 CREATED when creating a conducteur")
    void create_ShouldReturn201() {
        when(conducteurService.create(requestDto)).thenReturn(responseDto);

        ResponseEntity<ConducteurResponseDto> response = conducteurController.create(requestDto);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(response.getBody()).isEqualTo(responseDto);
        verify(conducteurService).create(requestDto);
    }

    @Test
    @DisplayName("Should return 200 OK when finding conducteur by ID")
    void findById_ShouldReturn200() {
        when(conducteurService.findById(1L)).thenReturn(responseDto);

        ResponseEntity<ConducteurResponseDto> response = conducteurController.findById(1L);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isEqualTo(responseDto);
    }

    @Test
    @DisplayName("Should return 200 OK with all conducteurs when no search parameter is provided")
    void getAll_WhenNoSearch_ShouldReturnAll() {
        when(conducteurService.findAll()).thenReturn(List.of(responseDto));

        ResponseEntity<List<ConducteurResponseDto>> response = conducteurController.getAll(null);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).hasSize(1);
    }

    @Test
    @DisplayName("Should return 200 OK with all conducteurs when search parameter is blank")
    void getAll_WhenBlankSearch_ShouldReturnAll() {
        when(conducteurService.findAll()).thenReturn(List.of(responseDto));

        ResponseEntity<List<ConducteurResponseDto>> response = conducteurController.getAll("   ");

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).hasSize(1);
    }

    @Test
    @DisplayName("Should return 200 OK with matching conducteurs when search parameter is provided")
    void getAll_WhenSearchProvided_ShouldReturnFiltered() {
        when(conducteurService.search("hamid")).thenReturn(List.of(responseDto));

        ResponseEntity<List<ConducteurResponseDto>> response = conducteurController.getAll("hamid");

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).hasSize(1);
    }

    @Test
    @DisplayName("Should return 200 OK when updating a conducteur")
    void update_ShouldReturn200() {
        when(conducteurService.update(1L, requestDto)).thenReturn(responseDto);

        ResponseEntity<ConducteurResponseDto> response = conducteurController.update(1L, requestDto);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isEqualTo(responseDto);
    }
}
