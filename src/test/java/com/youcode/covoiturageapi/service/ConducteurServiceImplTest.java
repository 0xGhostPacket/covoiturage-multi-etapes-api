package com.youcode.covoiturageapi.service;

import com.youcode.covoiturageapi.dto.ConducteurRequestDto;
import com.youcode.covoiturageapi.dto.ConducteurResponseDto;
import com.youcode.covoiturageapi.entity.Conducteur;
import com.youcode.covoiturageapi.exception.BusinessRuleException;
import com.youcode.covoiturageapi.exception.ResourceNotFoundException;
import com.youcode.covoiturageapi.mapper.ConducteurMapper;
import com.youcode.covoiturageapi.repository.ConducteurRepository;
import com.youcode.covoiturageapi.service.impl.ConducteurServiceImpl;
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
class ConducteurServiceImplTest {

    @Mock
    private ConducteurRepository conducteurRepository;

    @Mock
    private ConducteurMapper conducteurMapper;

    @InjectMocks
    private ConducteurServiceImpl conducteurService;

    private Conducteur conducteur;
    private ConducteurRequestDto requestDto;
    private ConducteurResponseDto responseDto;

    @BeforeEach
    void setUp() {
        conducteur = new Conducteur("PERMIS-123");
        conducteur.setId(1L);
        conducteur.setNom("Alami");
        conducteur.setPrenom("Hamid");
        conducteur.setEmail("hamid@example.com");
        conducteur.setTelephone("0611111111");

        requestDto = new ConducteurRequestDto("Alami", "Hamid", "hamid@example.com", "0611111111", "PERMIS-123");
        responseDto = new ConducteurResponseDto(1L, "Alami", "Hamid", "hamid@example.com", "0611111111", "PERMIS-123");
    }

    @Test
    @DisplayName("Should create conducteur successfully when email and permis are unique")
    void create_ShouldSucceed_WhenValid() {
        when(conducteurRepository.existsByEmail(requestDto.email())).thenReturn(false);
        when(conducteurRepository.existsByNumeroPermis(requestDto.numeroPermis())).thenReturn(false);
        when(conducteurMapper.toEntity(requestDto)).thenReturn(conducteur);
        when(conducteurRepository.save(conducteur)).thenReturn(conducteur);
        when(conducteurMapper.toResponseDto(conducteur)).thenReturn(responseDto);

        ConducteurResponseDto result = conducteurService.create(requestDto);

        assertThat(result).isNotNull();
        assertThat(result.id()).isEqualTo(1L);
        assertThat(result.email()).isEqualTo("hamid@example.com");
        verify(conducteurRepository).save(conducteur);
    }

    @Test
    @DisplayName("Should throw BusinessRuleException when email already exists during create")
    void create_ShouldThrow_WhenEmailExists() {
        when(conducteurRepository.existsByEmail(requestDto.email())).thenReturn(true);

        assertThatThrownBy(() -> conducteurService.create(requestDto))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("L'email est déjà utilisé");
    }

    @Test
    @DisplayName("Should throw BusinessRuleException when license number already exists during create")
    void create_ShouldThrow_WhenLicenseNumberExists() {
        when(conducteurRepository.existsByEmail(requestDto.email())).thenReturn(false);
        when(conducteurRepository.existsByNumeroPermis(requestDto.numeroPermis())).thenReturn(true);

        assertThatThrownBy(() -> conducteurService.create(requestDto))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("Le numéro de permis est déjà utilisé");
    }

    @Test
    @DisplayName("Should return conducteur response DTO when ID exists")
    void findById_ShouldReturnDto_WhenFound() {
        when(conducteurRepository.findById(1L)).thenReturn(Optional.of(conducteur));
        when(conducteurMapper.toResponseDto(conducteur)).thenReturn(responseDto);

        ConducteurResponseDto result = conducteurService.findById(1L);

        assertThat(result).isNotNull();
        assertThat(result.id()).isEqualTo(1L);
    }

    @Test
    @DisplayName("Should throw ResourceNotFoundException when conducteur ID does not exist")
    void findById_ShouldThrow_WhenNotFound() {
        when(conducteurRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> conducteurService.findById(99L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Conducteur introuvable avec l'id : 99");
    }

    @Test
    @DisplayName("Should return list of all conducteurs")
    void findAll_ShouldReturnList() {
        List<Conducteur> conducteurs = List.of(conducteur);
        List<ConducteurResponseDto> dtos = List.of(responseDto);
        when(conducteurRepository.findAll()).thenReturn(conducteurs);
        when(conducteurMapper.toResponseDtoList(conducteurs)).thenReturn(dtos);

        List<ConducteurResponseDto> result = conducteurService.findAll();

        assertThat(result).hasSize(1);
        assertThat(result.get(0).nom()).isEqualTo("Alami");
    }

    @Test
    @DisplayName("Should update conducteur successfully when inputs are valid")
    void update_ShouldSucceed_WhenValid() {
        ConducteurRequestDto updateDto = new ConducteurRequestDto("Alami", "Hamid Updated", "hamid.new@example.com", "0622222222", "PERMIS-999");
        when(conducteurRepository.findById(1L)).thenReturn(Optional.of(conducteur));
        when(conducteurRepository.existsByEmailAndIdNot(updateDto.email(), 1L)).thenReturn(false);
        when(conducteurRepository.existsByNumeroPermisAndIdNot(updateDto.numeroPermis(), 1L)).thenReturn(false);
        when(conducteurRepository.save(any(Conducteur.class))).thenReturn(conducteur);
        when(conducteurMapper.toResponseDto(conducteur)).thenReturn(responseDto);

        ConducteurResponseDto result = conducteurService.update(1L, updateDto);

        assertThat(result).isNotNull();
        verify(conducteurRepository).save(conducteur);
    }

    @Test
    @DisplayName("Should throw ResourceNotFoundException when updating non-existent conducteur")
    void update_ShouldThrow_WhenNotFound() {
        when(conducteurRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> conducteurService.update(99L, requestDto))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Conducteur introuvable avec l'id : 99");
    }

    @Test
    @DisplayName("Should throw BusinessRuleException when updating with duplicate email")
    void update_ShouldThrow_WhenDuplicateEmail() {
        when(conducteurRepository.findById(1L)).thenReturn(Optional.of(conducteur));
        when(conducteurRepository.existsByEmailAndIdNot(requestDto.email(), 1L)).thenReturn(true);

        assertThatThrownBy(() -> conducteurService.update(1L, requestDto))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("L'email est déjà utilisé par un autre conducteur");
    }

    @Test
    @DisplayName("Should throw BusinessRuleException when updating with duplicate permis")
    void update_ShouldThrow_WhenDuplicatePermis() {
        when(conducteurRepository.findById(1L)).thenReturn(Optional.of(conducteur));
        when(conducteurRepository.existsByEmailAndIdNot(requestDto.email(), 1L)).thenReturn(false);
        when(conducteurRepository.existsByNumeroPermisAndIdNot(requestDto.numeroPermis(), 1L)).thenReturn(true);

        assertThatThrownBy(() -> conducteurService.update(1L, requestDto))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("Le numéro de permis est déjà utilisé");
    }

    @Test
    @DisplayName("Should return search results matching query")
    void search_ShouldReturnMatchingConducteurs() {
        List<Conducteur> list = List.of(conducteur);
        List<ConducteurResponseDto> dtos = List.of(responseDto);
        when(conducteurRepository.findByNomContainingIgnoreCaseOrEmailContainingIgnoreCase("hamid", "hamid"))
                .thenReturn(list);
        when(conducteurMapper.toResponseDtoList(list)).thenReturn(dtos);

        List<ConducteurResponseDto> result = conducteurService.search("hamid");

        assertThat(result).hasSize(1);
        assertThat(result.get(0).email()).isEqualTo("hamid@example.com");
    }
}
