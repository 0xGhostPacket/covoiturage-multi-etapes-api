package com.youcode.covoiturageapi.service;

import com.youcode.covoiturageapi.dto.PassagerRequestDto;
import com.youcode.covoiturageapi.dto.PassagerResponseDto;
import com.youcode.covoiturageapi.entity.Passager;
import com.youcode.covoiturageapi.exception.BusinessRuleException;
import com.youcode.covoiturageapi.exception.ResourceNotFoundException;
import com.youcode.covoiturageapi.mapper.PassagerMapper;
import com.youcode.covoiturageapi.repository.PassagerRepository;
import com.youcode.covoiturageapi.service.impl.PassagerServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PassagerServiceImplTest {

    @Mock
    private PassagerRepository passagerRepository;

    @Mock
    private PassagerMapper passagerMapper;

    @InjectMocks
    private PassagerServiceImpl passagerService;

    private Passager passager;
    private PassagerRequestDto requestDto;
    private PassagerResponseDto responseDto;

    @BeforeEach
    void setUp() {
        passager = new Passager();
        passager.setId(1L);
        passager.setNom("Zahiri");
        passager.setPrenom("Salma");
        passager.setEmail("salma@example.com");
        passager.setTelephone("0666666661");

        requestDto = new PassagerRequestDto("Zahiri", "Salma", "salma@example.com", "0666666661");
        responseDto = new PassagerResponseDto(1L, "Zahiri", "Salma", "salma@example.com", "0666666661");
    }

    @Test
    @DisplayName("Should create passager successfully when email is unique")
    void create_ShouldSucceed_WhenValid() {
        when(passagerRepository.existsByEmail(requestDto.email())).thenReturn(false);
        when(passagerMapper.toEntity(requestDto)).thenReturn(passager);
        when(passagerRepository.save(passager)).thenReturn(passager);
        when(passagerMapper.toResponseDto(passager)).thenReturn(responseDto);

        PassagerResponseDto result = passagerService.create(requestDto);

        assertThat(result).isNotNull();
        assertThat(result.id()).isEqualTo(1L);
        assertThat(result.email()).isEqualTo("salma@example.com");
        verify(passagerRepository).save(passager);
    }

    @Test
    @DisplayName("Should throw BusinessRuleException when email already exists during create")
    void create_ShouldThrow_WhenEmailExists() {
        when(passagerRepository.existsByEmail(requestDto.email())).thenReturn(true);

        assertThatThrownBy(() -> passagerService.create(requestDto))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("L'email est déjà utilisé par un autre passager");
    }

    @Test
    @DisplayName("Should return passager response DTO when ID exists")
    void findById_ShouldReturnDto_WhenFound() {
        when(passagerRepository.findById(1L)).thenReturn(Optional.of(passager));
        when(passagerMapper.toResponseDto(passager)).thenReturn(responseDto);

        PassagerResponseDto result = passagerService.findById(1L);

        assertThat(result).isNotNull();
        assertThat(result.id()).isEqualTo(1L);
    }

    @Test
    @DisplayName("Should throw ResourceNotFoundException when passager ID does not exist")
    void findById_ShouldThrow_WhenNotFound() {
        when(passagerRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> passagerService.findById(99L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Passager introuvable avec l'id : 99");
    }

    @Test
    @DisplayName("Should return passager response DTO when email exists")
    void findByEmail_ShouldReturnDto_WhenFound() {
        when(passagerRepository.findByEmail("salma@example.com")).thenReturn(Optional.of(passager));
        when(passagerMapper.toResponseDto(passager)).thenReturn(responseDto);

        PassagerResponseDto result = passagerService.findByEmail("salma@example.com");

        assertThat(result).isNotNull();
        assertThat(result.email()).isEqualTo("salma@example.com");
    }

    @Test
    @DisplayName("Should throw ResourceNotFoundException when passager email does not exist")
    void findByEmail_ShouldThrow_WhenNotFound() {
        when(passagerRepository.findByEmail("unknown@example.com")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> passagerService.findByEmail("unknown@example.com"))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Passager introuvable avec l'email : unknown@example.com");
    }

    @Test
    @DisplayName("Should return list of all passagers")
    void findAll_ShouldReturnList() {
        List<Passager> list = List.of(passager);
        List<PassagerResponseDto> dtos = List.of(responseDto);
        when(passagerRepository.findAll()).thenReturn(list);
        when(passagerMapper.toResponseDtoList(list)).thenReturn(dtos);

        List<PassagerResponseDto> result = passagerService.findAll();

        assertThat(result).hasSize(1);
        assertThat(result.get(0).nom()).isEqualTo("Zahiri");
    }

    @Test
    @DisplayName("Should update passager successfully when inputs are valid")
    void update_ShouldSucceed_WhenValid() {
        PassagerRequestDto updateDto = new PassagerRequestDto("Zahiri", "Salma New", "salma.new@example.com", "0666666669");
        when(passagerRepository.findById(1L)).thenReturn(Optional.of(passager));
        when(passagerRepository.existsByEmailAndIdNot(updateDto.email(), 1L)).thenReturn(false);
        when(passagerRepository.save(any(Passager.class))).thenReturn(passager);
        when(passagerMapper.toResponseDto(passager)).thenReturn(responseDto);

        PassagerResponseDto result = passagerService.update(1L, updateDto);

        assertThat(result).isNotNull();
        verify(passagerRepository).save(passager);
    }

    @Test
    @DisplayName("Should throw ResourceNotFoundException when updating non-existent passager")
    void update_ShouldThrow_WhenNotFound() {
        when(passagerRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> passagerService.update(99L, requestDto))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Passager introuvable avec l'id : 99");
    }

    @Test
    @DisplayName("Should throw BusinessRuleException when updating with duplicate email")
    void update_ShouldThrow_WhenDuplicateEmail() {
        when(passagerRepository.findById(1L)).thenReturn(Optional.of(passager));
        when(passagerRepository.existsByEmailAndIdNot(requestDto.email(), 1L)).thenReturn(true);

        assertThatThrownBy(() -> passagerService.update(1L, requestDto))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("L'email est déjà utilisé par un autre passager");
    }
}
