package com.youcode.covoiturageapi.service;

import com.youcode.covoiturageapi.dto.PointArretRequestDto;
import com.youcode.covoiturageapi.dto.TrajetRequestDto;
import com.youcode.covoiturageapi.dto.TrajetResponseDto;
import com.youcode.covoiturageapi.entity.Conducteur;
import com.youcode.covoiturageapi.entity.PointArret;
import com.youcode.covoiturageapi.entity.Trajet;
import com.youcode.covoiturageapi.entity.Vehicule;
import com.youcode.covoiturageapi.enums.StatutTrajet;
import com.youcode.covoiturageapi.exception.BusinessRuleException;
import com.youcode.covoiturageapi.exception.ForbiddenActionException;
import com.youcode.covoiturageapi.exception.ResourceNotFoundException;
import com.youcode.covoiturageapi.mapper.PointArretMapper;
import com.youcode.covoiturageapi.mapper.TrajetMapper;
import com.youcode.covoiturageapi.repository.ConducteurRepository;
import com.youcode.covoiturageapi.repository.TrajetRepository;
import com.youcode.covoiturageapi.repository.VehiculeRepository;
import com.youcode.covoiturageapi.service.impl.TrajetServiceImpl;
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

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TrajetServiceImplTest {

    @Mock
    private TrajetRepository trajetRepository;
    @Mock
    private ConducteurRepository conducteurRepository;
    @Mock
    private VehiculeRepository vehiculeRepository;
    @Mock
    private TrajetMapper trajetMapper;
    @Mock
    private PointArretMapper pointArretMapper;

    @InjectMocks
    private TrajetServiceImpl trajetService;

    private Conducteur hamid;
    private Conducteur karim;
    private Vehicule dacia;
    private List<PointArretRequestDto> validStops;

    @BeforeEach
    void setUp() {
        hamid = new Conducteur();
        hamid.setId(1L);
        hamid.setNom("Alami");
        hamid.setPrenom("Hamid");

        karim = new Conducteur();
        karim.setId(2L);
        karim.setNom("Benani");
        karim.setPrenom("Karim");

        dacia = new Vehicule();
        dacia.setId(10L);
        dacia.setCapacite(4);
        dacia.setConducteur(hamid);

        validStops = List.of(
                new PointArretRequestDto("Rabat", 0, LocalTime.of(17, 0), BigDecimal.ZERO),
                new PointArretRequestDto("Casablanca", 1, LocalTime.of(18, 15), BigDecimal.valueOf(40)),
                new PointArretRequestDto("Settat", 2, LocalTime.of(19, 15), BigDecimal.valueOf(70)),
                new PointArretRequestDto("Marrakech", 3, LocalTime.of(21, 30), BigDecimal.valueOf(120))
        );
    }

    @Test
    @DisplayName("Should publish trip successfully when all rules are valid")
    void create_ShouldPublishTrip_WhenValid() {
        TrajetRequestDto request = new TrajetRequestDto(
                1L, 10L, LocalDateTime.now().plusDays(2), 3, validStops
        );

        when(conducteurRepository.findById(1L)).thenReturn(Optional.of(hamid));
        when(vehiculeRepository.findById(10L)).thenReturn(Optional.of(dacia));
        when(pointArretMapper.toEntity(any())).thenReturn(new PointArret());
        when(trajetRepository.save(any(Trajet.class))).thenAnswer(invocation -> invocation.getArgument(0));

        TrajetResponseDto expectedResponse = new TrajetResponseDto(
                100L, 1L, 10L, "Rabat", "Marrakech", request.dateDepart(), 3, 3, StatutTrajet.PUBLIE, List.of()
        );
        when(trajetMapper.toResponseDto(any(Trajet.class))).thenReturn(expectedResponse);

        TrajetResponseDto result = trajetService.create(request);

        assertThat(result).isNotNull();
        assertThat(result.statut()).isEqualTo(StatutTrajet.PUBLIE);
        assertThat(result.villeDepart()).isEqualTo("Rabat");
        assertThat(result.villeArrivee()).isEqualTo("Marrakech");
    }

    @Test
    @DisplayName("Should throw ResourceNotFoundException when conducteur does not exist")
    void create_ShouldThrow_WhenConducteurNotFound() {
        TrajetRequestDto request = new TrajetRequestDto(
                99L, 10L, LocalDateTime.now().plusDays(2), 3, validStops
        );
        when(conducteurRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> trajetService.create(request))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Conducteur introuvable avec l'id : 99");
    }

    @Test
    @DisplayName("Should throw ResourceNotFoundException when vehicule does not exist")
    void create_ShouldThrow_WhenVehiculeNotFound() {
        TrajetRequestDto request = new TrajetRequestDto(
                1L, 99L, LocalDateTime.now().plusDays(2), 3, validStops
        );
        when(conducteurRepository.findById(1L)).thenReturn(Optional.of(hamid));
        when(vehiculeRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> trajetService.create(request))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Véhicule introuvable avec l'id : 99");
    }

    @Test
    @DisplayName("Should throw ForbiddenActionException when driver uses another person's car (Scenario 8)")
    void create_ShouldThrowForbidden_WhenCarBelongsToAnotherDriver() {
        dacia.setConducteur(karim);

        TrajetRequestDto request = new TrajetRequestDto(
                1L, 10L, LocalDateTime.now().plusDays(2), 3, validStops
        );

        when(conducteurRepository.findById(1L)).thenReturn(Optional.of(hamid));
        when(vehiculeRepository.findById(10L)).thenReturn(Optional.of(dacia));

        assertThatThrownBy(() -> trajetService.create(request))
                .isInstanceOf(ForbiddenActionException.class)
                .hasMessageContaining("Ce véhicule n'appartient pas à ce conducteur");
    }

    @Test
    @DisplayName("Should throw BusinessRuleException when offered seats exceed vehicle capacity (Scenario 7)")
    void create_ShouldThrowException_WhenOfferedSeatsExceedCapacity() {
        TrajetRequestDto request = new TrajetRequestDto(
                1L, 10L, LocalDateTime.now().plusDays(2), 5, validStops
        );

        when(conducteurRepository.findById(1L)).thenReturn(Optional.of(hamid));
        when(vehiculeRepository.findById(10L)).thenReturn(Optional.of(dacia));

        assertThatThrownBy(() -> trajetService.create(request))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("dépasse la capacité du véhicule");
    }

    @Test
    @DisplayName("Should throw BusinessRuleException when stops are fewer than 2")
    void create_ShouldThrow_WhenFewerThan2Stops() {
        List<PointArretRequestDto> oneStop = List.of(
                new PointArretRequestDto("Rabat", 0, LocalTime.of(17, 0), BigDecimal.ZERO)
        );
        TrajetRequestDto request = new TrajetRequestDto(
                1L, 10L, LocalDateTime.now().plusDays(2), 3, oneStop
        );

        when(conducteurRepository.findById(1L)).thenReturn(Optional.of(hamid));
        when(vehiculeRepository.findById(10L)).thenReturn(Optional.of(dacia));

        assertThatThrownBy(() -> trajetService.create(request))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("au moins 2 points d'arrêt");
    }

    @Test
    @DisplayName("Should throw BusinessRuleException when first stop price is not zero")
    void create_ShouldThrow_WhenFirstStopPriceNotZero() {
        List<PointArretRequestDto> nonZeroStart = List.of(
                new PointArretRequestDto("Rabat", 0, LocalTime.of(17, 0), BigDecimal.valueOf(10)),
                new PointArretRequestDto("Casablanca", 1, LocalTime.of(18, 15), BigDecimal.valueOf(40))
        );
        TrajetRequestDto request = new TrajetRequestDto(
                1L, 10L, LocalDateTime.now().plusDays(2), 3, nonZeroStart
        );

        when(conducteurRepository.findById(1L)).thenReturn(Optional.of(hamid));
        when(vehiculeRepository.findById(10L)).thenReturn(Optional.of(dacia));

        assertThatThrownBy(() -> trajetService.create(request))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("Le prix du premier arrêt doit être 0.00");
    }

    @Test
    @DisplayName("Should throw BusinessRuleException when stop times are not strictly increasing")
    void create_ShouldThrow_WhenTimesNotIncreasing() {
        List<PointArretRequestDto> invalidTimes = List.of(
                new PointArretRequestDto("Rabat", 0, LocalTime.of(17, 0), BigDecimal.ZERO),
                new PointArretRequestDto("Casablanca", 1, LocalTime.of(16, 0), BigDecimal.valueOf(40))
        );
        TrajetRequestDto request = new TrajetRequestDto(
                1L, 10L, LocalDateTime.now().plusDays(2), 3, invalidTimes
        );

        when(conducteurRepository.findById(1L)).thenReturn(Optional.of(hamid));
        when(vehiculeRepository.findById(10L)).thenReturn(Optional.of(dacia));

        assertThatThrownBy(() -> trajetService.create(request))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("strictement croissantes");
    }

    @Test
    @DisplayName("Should throw BusinessRuleException when stop prices are not strictly increasing")
    void create_ShouldThrow_WhenPricesNotIncreasing() {
        List<PointArretRequestDto> invalidPrices = List.of(
                new PointArretRequestDto("Rabat", 0, LocalTime.of(17, 0), BigDecimal.ZERO),
                new PointArretRequestDto("Casablanca", 1, LocalTime.of(18, 0), BigDecimal.ZERO)
        );
        TrajetRequestDto request = new TrajetRequestDto(
                1L, 10L, LocalDateTime.now().plusDays(2), 3, invalidPrices
        );

        when(conducteurRepository.findById(1L)).thenReturn(Optional.of(hamid));
        when(vehiculeRepository.findById(10L)).thenReturn(Optional.of(dacia));

        assertThatThrownBy(() -> trajetService.create(request))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("prix doivent être strictement croissants");
    }

    @Test
    @DisplayName("Should throw BusinessRuleException when route has duplicate cities")
    void create_ShouldThrow_WhenDuplicateCities() {
        List<PointArretRequestDto> duplicateCities = List.of(
                new PointArretRequestDto("Rabat", 0, LocalTime.of(17, 0), BigDecimal.ZERO),
                new PointArretRequestDto("Casablanca", 1, LocalTime.of(18, 0), BigDecimal.valueOf(40)),
                new PointArretRequestDto("Rabat", 2, LocalTime.of(19, 0), BigDecimal.valueOf(80))
        );
        TrajetRequestDto request = new TrajetRequestDto(
                1L, 10L, LocalDateTime.now().plusDays(2), 3, duplicateCities
        );

        when(conducteurRepository.findById(1L)).thenReturn(Optional.of(hamid));
        when(vehiculeRepository.findById(10L)).thenReturn(Optional.of(dacia));

        assertThatThrownBy(() -> trajetService.create(request))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("ne peut apparaître qu'une seule fois");
    }

    @Test
    @DisplayName("Should return trajet response DTO when ID exists")
    void findById_ShouldReturnDto_WhenFound() {
        Trajet trajet = new Trajet();
        trajet.setId(100L);
        TrajetResponseDto dto = new TrajetResponseDto(
                100L, 1L, 10L, "Rabat", "Marrakech", LocalDateTime.now(), 3, 3, StatutTrajet.PUBLIE, List.of()
        );

        when(trajetRepository.findByIdWithDetails(100L)).thenReturn(Optional.of(trajet));
        when(trajetMapper.toResponseDto(trajet)).thenReturn(dto);

        TrajetResponseDto result = trajetService.findById(100L);

        assertThat(result).isNotNull();
        assertThat(result.id()).isEqualTo(100L);
    }

    @Test
    @DisplayName("Should throw ResourceNotFoundException when trajet ID not found")
    void findById_ShouldThrow_WhenNotFound() {
        when(trajetRepository.findByIdWithDetails(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> trajetService.findById(999L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Trajet introuvable avec l'id : 999");
    }

    @Test
    @DisplayName("Should return list of all trajets")
    void findAll_ShouldReturnList() {
        Trajet trajet = new Trajet();
        TrajetResponseDto dto = new TrajetResponseDto(
                100L, 1L, 10L, "Rabat", "Marrakech", LocalDateTime.now(), 3, 3, StatutTrajet.PUBLIE, List.of()
        );
        when(trajetRepository.findAll()).thenReturn(List.of(trajet));
        when(trajetMapper.toResponseDto(trajet)).thenReturn(dto);

        List<TrajetResponseDto> result = trajetService.findAll();

        assertThat(result).hasSize(1);
    }

    @Test
    @DisplayName("Should throw ResourceNotFoundException when terminating non-existent trip")
    void terminer_ShouldThrow_WhenNotFound() {
        when(trajetRepository.findByIdWithDetails(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> trajetService.terminer(999L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Trajet introuvable avec l'id : 999");
    }

    @Test
    @DisplayName("Should throw BusinessRuleException when terminating an already terminated trip")
    void terminer_ShouldThrow_WhenAlreadyTerminated() {
        Trajet trip = new Trajet();
        trip.setId(100L);
        trip.setStatut(StatutTrajet.TERMINE);

        when(trajetRepository.findByIdWithDetails(100L)).thenReturn(Optional.of(trip));

        assertThatThrownBy(() -> trajetService.terminer(100L))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("ne peut plus être modifié");
    }

    @Test
    @DisplayName("Should throw BusinessRuleException when terminating an already cancelled trip")
    void terminer_ShouldThrow_WhenAlreadyCancelled() {
        Trajet trip = new Trajet();
        trip.setId(100L);
        trip.setStatut(StatutTrajet.ANNULE);

        when(trajetRepository.findByIdWithDetails(100L)).thenReturn(Optional.of(trip));

        assertThatThrownBy(() -> trajetService.terminer(100L))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("ne peut plus être modifié");
    }

    @Test
    @DisplayName("Should throw BusinessRuleException when attempting to terminate trip before departure (Scenario 9)")
    void terminer_ShouldThrowException_WhenCalledBeforeDepartureTime() {
        Trajet tripTomorrow = new Trajet();
        tripTomorrow.setId(100L);
        tripTomorrow.setDateDepart(LocalDateTime.now().plusDays(1));
        tripTomorrow.setStatut(StatutTrajet.PUBLIE);

        when(trajetRepository.findByIdWithDetails(100L)).thenReturn(Optional.of(tripTomorrow));

        assertThatThrownBy(() -> trajetService.terminer(100L))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("après son heure de départ");
    }

    @Test
    @DisplayName("Should terminate trip successfully when past departure time")
    void terminer_ShouldSucceed_WhenValid() {
        Trajet tripPast = new Trajet();
        tripPast.setId(100L);
        tripPast.setDateDepart(LocalDateTime.now().minusHours(2));
        tripPast.setStatut(StatutTrajet.PUBLIE);

        TrajetResponseDto dto = new TrajetResponseDto(
                100L, 1L, 10L, "Rabat", "Marrakech", tripPast.getDateDepart(), 3, 3, StatutTrajet.TERMINE, List.of()
        );

        when(trajetRepository.findByIdWithDetails(100L)).thenReturn(Optional.of(tripPast));
        when(trajetRepository.save(tripPast)).thenReturn(tripPast);
        when(trajetMapper.toResponseDto(tripPast)).thenReturn(dto);

        TrajetResponseDto result = trajetService.terminer(100L);

        assertThat(result).isNotNull();
        assertThat(tripPast.getStatut()).isEqualTo(StatutTrajet.TERMINE);
        verify(trajetRepository).save(tripPast);
    }

    @Test
    @DisplayName("Should throw ResourceNotFoundException when cancelling non-existent trip")
    void annuler_ShouldThrow_WhenNotFound() {
        when(trajetRepository.findByIdWithDetails(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> trajetService.annuler(999L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Trajet introuvable avec l'id : 999");
    }

    @Test
    @DisplayName("Should throw BusinessRuleException when cancelling already terminated or cancelled trip")
    void annuler_ShouldThrow_WhenAlreadyFinal() {
        Trajet trip = new Trajet();
        trip.setId(100L);
        trip.setStatut(StatutTrajet.TERMINE);

        when(trajetRepository.findByIdWithDetails(100L)).thenReturn(Optional.of(trip));

        assertThatThrownBy(() -> trajetService.annuler(100L))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("ne peut plus être modifié");
    }

    @Test
    @DisplayName("Should cancel trip successfully when status is PUBLIE")
    void annuler_ShouldSucceed_WhenValid() {
        Trajet trip = new Trajet();
        trip.setId(100L);
        trip.setStatut(StatutTrajet.PUBLIE);

        TrajetResponseDto dto = new TrajetResponseDto(
                100L, 1L, 10L, "Rabat", "Marrakech", LocalDateTime.now(), 3, 3, StatutTrajet.ANNULE, List.of()
        );

        when(trajetRepository.findByIdWithDetails(100L)).thenReturn(Optional.of(trip));
        when(trajetRepository.save(trip)).thenReturn(trip);
        when(trajetMapper.toResponseDto(trip)).thenReturn(dto);

        TrajetResponseDto result = trajetService.annuler(100L);

        assertThat(result).isNotNull();
        assertThat(trip.getStatut()).isEqualTo(StatutTrajet.ANNULE);
        verify(trajetRepository).save(trip);
    }

    @Test
    @DisplayName("Should return paged trips when search is executed")
    void search_ShouldReturnPagedResults() {
        LocalDate date = LocalDate.now().plusDays(2);
        Pageable pageable = PageRequest.of(0, 10);
        Trajet trip = new Trajet();
        Page<Trajet> page = new PageImpl<>(List.of(trip), pageable, 1);

        TrajetResponseDto dto = new TrajetResponseDto(
                100L, 1L, 10L, "Rabat", "Marrakech", LocalDateTime.now(), 3, 3, StatutTrajet.PUBLIE, List.of()
        );

        when(trajetRepository.searchTrajets(
                eq("Rabat"), eq("Marrakech"), eq(StatutTrajet.PUBLIE),
                any(LocalDateTime.class), any(LocalDateTime.class), eq(pageable)
        )).thenReturn(page);
        when(trajetMapper.toResponseDto(trip)).thenReturn(dto);

        Page<TrajetResponseDto> result = trajetService.search("Rabat", "Marrakech", date, pageable);

        assertThat(result).isNotNull();
        assertThat(result.getContent()).hasSize(1);
    }
}
