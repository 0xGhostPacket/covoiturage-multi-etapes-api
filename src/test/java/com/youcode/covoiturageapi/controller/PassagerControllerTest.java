package com.youcode.covoiturageapi.controller;

import com.youcode.covoiturageapi.dto.PassagerRequestDto;
import com.youcode.covoiturageapi.dto.PassagerResponseDto;
import com.youcode.covoiturageapi.service.PassagerService;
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
class PassagerControllerTest {

    @Mock
    private PassagerService passagerService;

    @InjectMocks
    private PassagerController passagerController;

    private PassagerRequestDto requestDto;
    private PassagerResponseDto responseDto;

    @BeforeEach
    void setUp() {
        requestDto = new PassagerRequestDto("Zahiri", "Salma", "salma@example.com", "0666666661");
        responseDto = new PassagerResponseDto(1L, "Zahiri", "Salma", "salma@example.com", "0666666661");
    }

    @Test
    @DisplayName("Should return 201 CREATED when creating a passager")
    void create_ShouldReturn201() {
        when(passagerService.create(requestDto)).thenReturn(responseDto);

        ResponseEntity<PassagerResponseDto> response = passagerController.create(requestDto);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(response.getBody()).isEqualTo(responseDto);
        verify(passagerService).create(requestDto);
    }

    @Test
    @DisplayName("Should return 200 OK when finding passager by ID")
    void findById_ShouldReturn200() {
        when(passagerService.findById(1L)).thenReturn(responseDto);

        ResponseEntity<PassagerResponseDto> response = passagerController.findById(1L);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isEqualTo(responseDto);
    }

    @Test
    @DisplayName("Should return 200 OK with all passagers when no email parameter is provided")
    void getAll_WhenNoEmail_ShouldReturnAll() {
        when(passagerService.findAll()).thenReturn(List.of(responseDto));

        ResponseEntity<List<PassagerResponseDto>> response = passagerController.getAll(null);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).hasSize(1);
    }

    @Test
    @DisplayName("Should return 200 OK with all passagers when email parameter is blank")
    void getAll_WhenBlankEmail_ShouldReturnAll() {
        when(passagerService.findAll()).thenReturn(List.of(responseDto));

        ResponseEntity<List<PassagerResponseDto>> response = passagerController.getAll("   ");

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).hasSize(1);
    }

    @Test
    @DisplayName("Should return 200 OK with matching passager list when email parameter is provided")
    void getAll_WhenEmailProvided_ShouldReturnSingleItemList() {
        when(passagerService.findByEmail("salma@example.com")).thenReturn(responseDto);

        ResponseEntity<List<PassagerResponseDto>> response = passagerController.getAll("salma@example.com");

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).containsExactly(responseDto);
    }

    @Test
    @DisplayName("Should return 200 OK when updating a passager")
    void update_ShouldReturn200() {
        when(passagerService.update(1L, requestDto)).thenReturn(responseDto);

        ResponseEntity<PassagerResponseDto> response = passagerController.update(1L, requestDto);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isEqualTo(responseDto);
    }
}
