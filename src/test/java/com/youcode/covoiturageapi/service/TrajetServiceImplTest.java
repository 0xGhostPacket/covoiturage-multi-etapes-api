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

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TrajetServiceImplTest {

    // 1. Create the fake mock dependencies:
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

    // 2. Inject the mocks into the REAL service:
    @InjectMocks
    private TrajetServiceImpl trajetService;

    // Test fixtures (dummy objects reused across tests)
    private Conducteur hamid;
    private Conducteur karim;
    private Vehicule dacia;
    private List<PointArretRequestDto> validStops;

    @BeforeEach
    void setUp() {
        // Arrange common test data:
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
        dacia.setConducteur(hamid); // Owned by Hamid!

        validStops = List.of(
                new PointArretRequestDto("Rabat", 0, LocalTime.of(17, 0), BigDecimal.ZERO),
                new PointArretRequestDto("Casablanca", 1, LocalTime.of(18, 15), BigDecimal.valueOf(40)),
                new PointArretRequestDto("Settat", 2, LocalTime.of(19, 15), BigDecimal.valueOf(70)),
                new PointArretRequestDto("Marrakech", 3, LocalTime.of(21, 30), BigDecimal.valueOf(120))
        );
    }

    // ─────────────────────────────────────────────────────────────
    // TEST 1: NOMINAL CASE (Happy Path)
    // ─────────────────────────────────────────────────────────────
    @Test
    @DisplayName("Should publish trip successfully when all rules are valid")
    void create_ShouldPublishTrip_WhenValid() {
        // ARRANGE:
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

        // ACT:
        TrajetResponseDto result = trajetService.create(request);

        // ASSERT:
        assertThat(result).isNotNull();
        assertThat(result.statut()).isEqualTo(StatutTrajet.PUBLIE);
        assertThat(result.villeDepart()).isEqualTo("Rabat");
        assertThat(result.villeArrivee()).isEqualTo("Marrakech");
    }

    // ─────────────────────────────────────────────────────────────
    // TEST 2: SCENARIO 8 (Forbidden Car Ownership)
    // ─────────────────────────────────────────────────────────────
    @Test
    @DisplayName("Should throw ForbiddenActionException when driver uses another person's car")
    void create_ShouldThrowForbidden_WhenCarBelongsToAnotherDriver() {
        // ARRANGE: Dacia belongs to Karim (ID 2), but Hamid (ID 1) tries to publish with it!
        dacia.setConducteur(karim);

        TrajetRequestDto request = new TrajetRequestDto(
                1L, 10L, LocalDateTime.now().plusDays(2), 3, validStops
        );

        when(conducteurRepository.findById(1L)).thenReturn(Optional.of(hamid));
        when(vehiculeRepository.findById(10L)).thenReturn(Optional.of(dacia));

        // ACT & ASSERT:
        assertThatThrownBy(() -> trajetService.create(request))
                .isInstanceOf(ForbiddenActionException.class)
                .hasMessageContaining("Ce véhicule n'appartient pas à ce conducteur");
    }

    // ─────────────────────────────────────────────────────────────
    // TEST 3: SCENARIO 7 (Offered Seats > Car Capacity)
    // ─────────────────────────────────────────────────────────────
    @Test
    @DisplayName("Should throw BusinessRuleException when offered seats exceed vehicle capacity")
    void create_ShouldThrowException_WhenOfferedSeatsExceedCapacity() {
        // ARRANGE: Car capacity is 4, but Hamid proposes 5 seats!
        TrajetRequestDto request = new TrajetRequestDto(
                1L, 10L, LocalDateTime.now().plusDays(2), 5, validStops
        );

        when(conducteurRepository.findById(1L)).thenReturn(Optional.of(hamid));
        when(vehiculeRepository.findById(10L)).thenReturn(Optional.of(dacia));

        // ACT & ASSERT:
        assertThatThrownBy(() -> trajetService.create(request))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("dépasse la capacité du véhicule");
    }

    // ─────────────────────────────────────────────────────────────
    // TEST 4: SCENARIO 9 (Terminate Trip Before Departure Time)
    // ─────────────────────────────────────────────────────────────
    @Test
    @DisplayName("Should throw BusinessRuleException when attempting to terminate trip before departure")
    void terminer_ShouldThrowException_WhenCalledBeforeDepartureTime() {
        // ARRANGE: Trip is scheduled for tomorrow!
        Trajet tripTomorrow = new Trajet();
        tripTomorrow.setId(100L);
        tripTomorrow.setDateDepart(LocalDateTime.now().plusDays(1));
        tripTomorrow.setStatut(StatutTrajet.PUBLIE);

        when(trajetRepository.findByIdWithDetails(100L)).thenReturn(Optional.of(tripTomorrow));

        // ACT & ASSERT:
        assertThatThrownBy(() -> trajetService.terminer(100L))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("après son heure de départ");
    }
}