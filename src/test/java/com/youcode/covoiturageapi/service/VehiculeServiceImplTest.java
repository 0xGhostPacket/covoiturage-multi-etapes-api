package com.youcode.covoiturageapi.service;

import com.youcode.covoiturageapi.dto.VehiculeRequestDto;
import com.youcode.covoiturageapi.dto.VehiculeResponseDto;
import com.youcode.covoiturageapi.entity.Conducteur;
import com.youcode.covoiturageapi.entity.Vehicule;
import com.youcode.covoiturageapi.exception.BusinessRuleException;
import com.youcode.covoiturageapi.exception.ResourceNotFoundException;
import com.youcode.covoiturageapi.mapper.VehiculeMapper;
import com.youcode.covoiturageapi.repository.ConducteurRepository;
import com.youcode.covoiturageapi.repository.TrajetRepository;
import com.youcode.covoiturageapi.repository.VehiculeRepository;
import com.youcode.covoiturageapi.service.impl.VehiculeServiceImpl;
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
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class VehiculeServiceImplTest {

    @Mock
    private VehiculeRepository vehiculeRepository;

    @Mock
    private VehiculeMapper vehiculeMapper;

    @Mock
    private ConducteurRepository conducteurRepository;

    @Mock
    private TrajetRepository trajetRepository;

    @InjectMocks
    private VehiculeServiceImpl vehiculeService;

    private Conducteur conducteur;
    private Vehicule vehicule;
    private VehiculeRequestDto requestDto;
    private VehiculeResponseDto responseDto;

    @BeforeEach
    void setUp() {
        conducteur = new Conducteur("PERMIS-001");
        conducteur.setId(1L);

        vehicule = new Vehicule(10L, "Dacia", "Logan", "12345-A-1", 4, "Gris", conducteur);
        requestDto = new VehiculeRequestDto(1L, "Dacia", "Logan", "12345-A-1", 4, "Gris");
        responseDto = new VehiculeResponseDto(10L, "Dacia", "Logan", "12345-A-1", "Gris", 4, 1L);
    }

    @Test
    @DisplayName("Should create vehicule successfully when driver exists and plate is unique")
    void create_ShouldSucceed_WhenValid() {
        when(conducteurRepository.findById(1L)).thenReturn(Optional.of(conducteur));
        when(vehiculeRepository.existsByImmatriculation(requestDto.immatriculation())).thenReturn(false);
        when(vehiculeMapper.toEntity(requestDto)).thenReturn(vehicule);
        when(vehiculeRepository.save(vehicule)).thenReturn(vehicule);
        when(vehiculeMapper.toResponseDto(vehicule)).thenReturn(responseDto);

        VehiculeResponseDto result = vehiculeService.create(requestDto);

        assertThat(result).isNotNull();
        assertThat(result.id()).isEqualTo(10L);
        assertThat(result.immatriculation()).isEqualTo("12345-A-1");
        verify(vehiculeRepository).save(vehicule);
    }

    @Test
    @DisplayName("Should throw ResourceNotFoundException when conducteur does not exist during create")
    void create_ShouldThrow_WhenConducteurNotFound() {
        when(conducteurRepository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> vehiculeService.create(requestDto))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Conducteur introuvable avec l'id : 1");
    }

    @Test
    @DisplayName("Should throw BusinessRuleException when license plate already exists during create")
    void create_ShouldThrow_WhenPlateExists() {
        when(conducteurRepository.findById(1L)).thenReturn(Optional.of(conducteur));
        when(vehiculeRepository.existsByImmatriculation(requestDto.immatriculation())).thenReturn(true);

        assertThatThrownBy(() -> vehiculeService.create(requestDto))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("Un véhicule avec cette immatriculation existe déjà");
    }

    @Test
    @DisplayName("Should return vehicule response DTO when ID exists")
    void findById_ShouldReturnDto_WhenFound() {
        when(vehiculeRepository.findById(10L)).thenReturn(Optional.of(vehicule));
        when(vehiculeMapper.toResponseDto(vehicule)).thenReturn(responseDto);

        VehiculeResponseDto result = vehiculeService.findById(10L);

        assertThat(result).isNotNull();
        assertThat(result.id()).isEqualTo(10L);
    }

    @Test
    @DisplayName("Should throw ResourceNotFoundException when vehicule ID does not exist")
    void findById_ShouldThrow_WhenNotFound() {
        when(vehiculeRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> vehiculeService.findById(99L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Véhicule introuvable avec l'id : 99");
    }

    @Test
    @DisplayName("Should return list of vehicules by conducteur ID")
    void findByConducteurId_ShouldReturnList() {
        List<Vehicule> list = List.of(vehicule);
        List<VehiculeResponseDto> dtos = List.of(responseDto);
        when(vehiculeRepository.findByConducteurId(1L)).thenReturn(list);
        when(vehiculeMapper.toResponseDtoList(list)).thenReturn(dtos);

        List<VehiculeResponseDto> result = vehiculeService.findByConducteurId(1L);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).marque()).isEqualTo("Dacia");
    }

    @Test
    @DisplayName("Should update vehicule successfully when inputs are valid")
    void update_ShouldSucceed_WhenValid() {
        VehiculeRequestDto updateDto = new VehiculeRequestDto(1L, "Renault", "Clio", "99999-B-2", 5, "Noir");
        when(vehiculeRepository.findById(10L)).thenReturn(Optional.of(vehicule));
        when(vehiculeRepository.existsByImmatriculationAndIdNot(updateDto.immatriculation(), 10L)).thenReturn(false);
        when(vehiculeRepository.save(any(Vehicule.class))).thenReturn(vehicule);
        when(vehiculeMapper.toResponseDto(vehicule)).thenReturn(responseDto);

        VehiculeResponseDto result = vehiculeService.update(10L, updateDto);

        assertThat(result).isNotNull();
        verify(vehiculeRepository).save(vehicule);
    }

    @Test
    @DisplayName("Should throw ResourceNotFoundException when updating non-existent vehicule")
    void update_ShouldThrow_WhenNotFound() {
        when(vehiculeRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> vehiculeService.update(99L, requestDto))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Véhicule introuvable avec l'id : 99");
    }

    @Test
    @DisplayName("Should throw BusinessRuleException when updating with plate used by another vehicle")
    void update_ShouldThrow_WhenPlateUsedByAnother() {
        when(vehiculeRepository.findById(10L)).thenReturn(Optional.of(vehicule));
        when(vehiculeRepository.existsByImmatriculationAndIdNot(requestDto.immatriculation(), 10L)).thenReturn(true);

        assertThatThrownBy(() -> vehiculeService.update(10L, requestDto))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("Un autre véhicule possède déjà cette immatriculation");
    }

    @Test
    @DisplayName("Should delete vehicule successfully when not associated with any trip")
    void delete_ShouldSucceed_WhenNotAssociatedWithTrips() {
        when(vehiculeRepository.findById(10L)).thenReturn(Optional.of(vehicule));
        when(trajetRepository.existsByVehiculeId(10L)).thenReturn(false);

        vehiculeService.delete(10L);

        verify(vehiculeRepository).delete(vehicule);
    }

    @Test
    @DisplayName("Should throw ResourceNotFoundException when deleting non-existent vehicule")
    void delete_ShouldThrow_WhenNotFound() {
        when(vehiculeRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> vehiculeService.delete(99L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Véhicule introuvable avec l'id : 99");
        verify(vehiculeRepository, never()).delete(any());
    }

    @Test
    @DisplayName("Should throw BusinessRuleException when deleting vehicule associated with trips")
    void delete_ShouldThrow_WhenAssociatedWithTrips() {
        when(vehiculeRepository.findById(10L)).thenReturn(Optional.of(vehicule));
        when(trajetRepository.existsByVehiculeId(10L)).thenReturn(true);

        assertThatThrownBy(() -> vehiculeService.delete(10L))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("Impossible de supprimer ce vehicule car il est associe a un ou plusieurs trajets");
        verify(vehiculeRepository, never()).delete(any());
    }
}
