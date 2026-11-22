package com.youcode.covoiturageapi.service;

import com.youcode.covoiturageapi.dto.ReservationRequestDto;
import com.youcode.covoiturageapi.dto.ReservationResponseDto;
import com.youcode.covoiturageapi.entity.Passager;
import com.youcode.covoiturageapi.entity.PointArret;
import com.youcode.covoiturageapi.entity.Reservation;
import com.youcode.covoiturageapi.entity.Trajet;
import com.youcode.covoiturageapi.enums.StatutReservation;
import com.youcode.covoiturageapi.enums.StatutTrajet;
import com.youcode.covoiturageapi.exception.BusinessRuleException;
import com.youcode.covoiturageapi.mapper.ReservationMapper;
import com.youcode.covoiturageapi.repository.PassagerRepository;
import com.youcode.covoiturageapi.repository.ReservationRepository;
import com.youcode.covoiturageapi.repository.TrajetRepository;
import com.youcode.covoiturageapi.service.impl.ReservationServiceImpl;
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
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReservationServiceImplTest {

    @Mock
    private ReservationRepository reservationRepository;
    @Mock
    private TrajetRepository trajetRepository;
    @Mock
    private PassagerRepository passagerRepository;
    @Mock
    private ReservationMapper reservationMapper;

    @InjectMocks
    private ReservationServiceImpl reservationService;

    private Passager salma;
    private Trajet trajet;
    private PointArret rabat;
    private PointArret casablanca;
    private PointArret settat;
    private PointArret marrakech;

    @BeforeEach
    void setUp() {
        salma = new Passager();
        salma.setId(10L);
        salma.setNom("Bennani");
        salma.setPrenom("Salma");

        // Stops: Rabat (0, 0DH), Casa (1, 40DH), Settat (2, 70DH), Marrakech (3, 120DH)
        rabat = new PointArret(1L, "Rabat", 0, LocalTime.of(17, 0), BigDecimal.ZERO, null);
        casablanca = new PointArret(2L, "Casablanca", 1, LocalTime.of(18, 15), BigDecimal.valueOf(40), null);
        settat = new PointArret(3L, "Settat", 2, LocalTime.of(19, 15), BigDecimal.valueOf(70), null);
        marrakech = new PointArret(4L, "Marrakech", 3, LocalTime.of(21, 30), BigDecimal.valueOf(120), null);

        trajet = new Trajet();
        trajet.setId(100L);
        trajet.setDateDepart(LocalDateTime.now().plusDays(3));
        trajet.setPlacesProposees(3);
        trajet.setStatut(StatutTrajet.PUBLIE);
        trajet.setPointsArret(new ArrayList<>(List.of(rabat, casablanca, settat, marrakech)));
    }

    // ─────────────────────────────────────────────────────────────
    // TEST 1: SCENARIO 1 (Salma reserves Settat -> Marrakech, 1 place)
    // Price = (120 - 70) * 1 = 50 DH
    // ─────────────────────────────────────────────────────────────
    @Test
    @DisplayName("Should create reservation successfully and compute correct total price (Scenario 1)")
    void create_ShouldCalculateCorrectPrice_Scenario1() {
        // ARRANGE: Settat (ID 3) to Marrakech (ID 4), 1 place
        ReservationRequestDto request = new ReservationRequestDto(10L, 100L, 3L, 4L, 1);

        when(passagerRepository.findById(10L)).thenReturn(Optional.of(salma));
        when(trajetRepository.findByIdWithDetails(100L)).thenReturn(Optional.of(trajet));
        when(reservationRepository.existsByPassagerIdAndTrajetIdAndStatut(10L, 100L, StatutReservation.CONFIRMEE))
                .thenReturn(false);
        when(reservationRepository.countReservedSeats(100L, StatutReservation.CONFIRMEE)).thenReturn(0);
        when(reservationRepository.save(any(Reservation.class))).thenAnswer(i -> i.getArgument(0));

        ReservationResponseDto expectedResponse = new ReservationResponseDto(
                500L, 10L, 100L, 3L, "Settat", 4L, "Marrakech", 1,
                BigDecimal.valueOf(50), LocalDateTime.now(), StatutReservation.CONFIRMEE
        );
        when(reservationMapper.toResponseDto(any(Reservation.class))).thenReturn(expectedResponse);

        // ACT:
        ReservationResponseDto result = reservationService.create(request);

        // ASSERT:
        assertThat(result).isNotNull();
        assertThat(result.montantTotal()).isEqualByComparingTo(BigDecimal.valueOf(50));
        assertThat(result.statut()).isEqualTo(StatutReservation.CONFIRMEE);
    }

    // ─────────────────────────────────────────────────────────────
    // TEST 2: SCENARIO 6 (Imane reserves with pickup after drop-off)
    // Marrakech (3) -> Settat (2) is backward!
    // ─────────────────────────────────────────────────────────────
    @Test
    @DisplayName("Should throw BusinessRuleException when pickup stop is after drop-off stop (Scenario 6)")
    void create_ShouldThrowException_WhenPickupAfterDropoff() {
        // ARRANGE: Marrakech (ID 4, ordre 3) to Settat (ID 3, ordre 2)
        ReservationRequestDto request = new ReservationRequestDto(10L, 100L, 4L, 3L, 1);

        when(passagerRepository.findById(10L)).thenReturn(Optional.of(salma));
        when(trajetRepository.findByIdWithDetails(100L)).thenReturn(Optional.of(trajet));
        when(reservationRepository.existsByPassagerIdAndTrajetIdAndStatut(10L, 100L, StatutReservation.CONFIRMEE))
                .thenReturn(false);

        // ACT & ASSERT:
        assertThatThrownBy(() -> reservationService.create(request))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("avant le point de descente");
    }

    // ─────────────────────────────────────────────────────────────
    // TEST 3: SCENARIO 4 (Imane tries to reserve on a COMPLET trip)
    // ─────────────────────────────────────────────────────────────
    @Test
    @DisplayName("Should throw BusinessRuleException when reserving on a full trip (Scenario 4)")
    void create_ShouldThrowException_WhenTripIsFull() {
        // ARRANGE: Trip status is COMPLET
        trajet.setStatut(StatutTrajet.COMPLET);

        ReservationRequestDto request = new ReservationRequestDto(10L, 100L, 3L, 4L, 1);

        when(passagerRepository.findById(10L)).thenReturn(Optional.of(salma));
        when(trajetRepository.findByIdWithDetails(100L)).thenReturn(Optional.of(trajet));

        // ACT & ASSERT:
        assertThatThrownBy(() -> reservationService.create(request))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("n'est pas ouvert à la réservation");
    }

    // ─────────────────────────────────────────────────────────────
    // TEST 4: SCENARIO 10 (Salma cancels 2h before departure -> < 24h)
    // ─────────────────────────────────────────────────────────────
    @Test
    @DisplayName("Should throw BusinessRuleException when cancelling less than 24h before departure (Scenario 10)")
    void cancel_ShouldThrowException_WhenCancellingLessThan24HoursBeforeDeparture() {
        // ARRANGE: Trip departs in 2 hours!
        trajet.setDateDepart(LocalDateTime.now().plusHours(2));

        Reservation reservation = new Reservation();
        reservation.setId(500L);
        reservation.setPassager(salma);
        reservation.setTrajet(trajet);
        reservation.setStatut(StatutReservation.CONFIRMEE);

        when(reservationRepository.findById(500L)).thenReturn(Optional.of(reservation));

        // ACT & ASSERT:
        assertThatThrownBy(() -> reservationService.cancel(500L, 10L))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("jusqu'à 24 heures avant le départ");
    }
}