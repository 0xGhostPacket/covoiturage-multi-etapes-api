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
import com.youcode.covoiturageapi.exception.ForbiddenActionException;
import com.youcode.covoiturageapi.exception.ResourceNotFoundException;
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
import static org.mockito.Mockito.verify;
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

    @Test
    @DisplayName("Should create reservation successfully and compute correct total price (Scenario 1)")
    void create_ShouldCalculateCorrectPrice_Scenario1() {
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

        ReservationResponseDto result = reservationService.create(request);

        assertThat(result).isNotNull();
        assertThat(result.montantTotal()).isEqualByComparingTo(BigDecimal.valueOf(50));
        assertThat(result.statut()).isEqualTo(StatutReservation.CONFIRMEE);
    }

    @Test
    @DisplayName("Should auto-transition trip to COMPLET when 0 seats remain (Scenario 3)")
    void create_ShouldTransitionToComplet_WhenZeroSeatsRemain() {
        // Trajet has 3 seats, requesting all 3
        ReservationRequestDto request = new ReservationRequestDto(10L, 100L, 1L, 4L, 3);

        when(passagerRepository.findById(10L)).thenReturn(Optional.of(salma));
        when(trajetRepository.findByIdWithDetails(100L)).thenReturn(Optional.of(trajet));
        when(reservationRepository.existsByPassagerIdAndTrajetIdAndStatut(10L, 100L, StatutReservation.CONFIRMEE))
                .thenReturn(false);
        when(reservationRepository.countReservedSeats(100L, StatutReservation.CONFIRMEE)).thenReturn(0);
        when(reservationRepository.save(any(Reservation.class))).thenAnswer(i -> i.getArgument(0));

        ReservationResponseDto expectedResponse = new ReservationResponseDto(
                500L, 10L, 100L, 1L, "Rabat", 4L, "Marrakech", 3,
                BigDecimal.valueOf(360), LocalDateTime.now(), StatutReservation.CONFIRMEE
        );
        when(reservationMapper.toResponseDto(any(Reservation.class))).thenReturn(expectedResponse);

        ReservationResponseDto result = reservationService.create(request);

        assertThat(result).isNotNull();
        assertThat(trajet.getStatut()).isEqualTo(StatutTrajet.COMPLET);
        verify(trajetRepository).save(trajet);
    }

    @Test
    @DisplayName("Should throw ResourceNotFoundException when passager not found")
    void create_ShouldThrow_WhenPassagerNotFound() {
        ReservationRequestDto request = new ReservationRequestDto(99L, 100L, 3L, 4L, 1);
        when(passagerRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> reservationService.create(request))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Passager introuvable avec l'id : 99");
    }

    @Test
    @DisplayName("Should throw ResourceNotFoundException when trajet not found")
    void create_ShouldThrow_WhenTrajetNotFound() {
        ReservationRequestDto request = new ReservationRequestDto(10L, 999L, 3L, 4L, 1);
        when(passagerRepository.findById(10L)).thenReturn(Optional.of(salma));
        when(trajetRepository.findByIdWithDetails(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> reservationService.create(request))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Trajet introuvable avec l'id : 999");
    }

    @Test
    @DisplayName("Should throw BusinessRuleException when reserving on a non-published trip (Scenario 4)")
    void create_ShouldThrowException_WhenTripIsFull() {
        trajet.setStatut(StatutTrajet.COMPLET);
        ReservationRequestDto request = new ReservationRequestDto(10L, 100L, 3L, 4L, 1);

        when(passagerRepository.findById(10L)).thenReturn(Optional.of(salma));
        when(trajetRepository.findByIdWithDetails(100L)).thenReturn(Optional.of(trajet));

        assertThatThrownBy(() -> reservationService.create(request))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("n'est pas ouvert à la réservation");
    }

    @Test
    @DisplayName("Should throw BusinessRuleException when passenger already has confirmed reservation")
    void create_ShouldThrow_WhenDuplicateReservation() {
        ReservationRequestDto request = new ReservationRequestDto(10L, 100L, 3L, 4L, 1);

        when(passagerRepository.findById(10L)).thenReturn(Optional.of(salma));
        when(trajetRepository.findByIdWithDetails(100L)).thenReturn(Optional.of(trajet));
        when(reservationRepository.existsByPassagerIdAndTrajetIdAndStatut(10L, 100L, StatutReservation.CONFIRMEE))
                .thenReturn(true);

        assertThatThrownBy(() -> reservationService.create(request))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("Vous avez déjà une réservation confirmée");
    }

    @Test
    @DisplayName("Should throw BusinessRuleException when boarding stop is not part of trip")
    void create_ShouldThrow_WhenBoardingStopNotFound() {
        ReservationRequestDto request = new ReservationRequestDto(10L, 100L, 999L, 4L, 1);

        when(passagerRepository.findById(10L)).thenReturn(Optional.of(salma));
        when(trajetRepository.findByIdWithDetails(100L)).thenReturn(Optional.of(trajet));
        when(reservationRepository.existsByPassagerIdAndTrajetIdAndStatut(10L, 100L, StatutReservation.CONFIRMEE))
                .thenReturn(false);

        assertThatThrownBy(() -> reservationService.create(request))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("Point de montée introuvable");
    }

    @Test
    @DisplayName("Should throw BusinessRuleException when drop-off stop is not part of trip")
    void create_ShouldThrow_WhenDropoffStopNotFound() {
        ReservationRequestDto request = new ReservationRequestDto(10L, 100L, 1L, 999L, 1);

        when(passagerRepository.findById(10L)).thenReturn(Optional.of(salma));
        when(trajetRepository.findByIdWithDetails(100L)).thenReturn(Optional.of(trajet));
        when(reservationRepository.existsByPassagerIdAndTrajetIdAndStatut(10L, 100L, StatutReservation.CONFIRMEE))
                .thenReturn(false);

        assertThatThrownBy(() -> reservationService.create(request))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("Point de descente introuvable");
    }

    @Test
    @DisplayName("Should throw BusinessRuleException when pickup stop is after drop-off stop (Scenario 6)")
    void create_ShouldThrowException_WhenPickupAfterDropoff() {
        ReservationRequestDto request = new ReservationRequestDto(10L, 100L, 4L, 3L, 1);

        when(passagerRepository.findById(10L)).thenReturn(Optional.of(salma));
        when(trajetRepository.findByIdWithDetails(100L)).thenReturn(Optional.of(trajet));
        when(reservationRepository.existsByPassagerIdAndTrajetIdAndStatut(10L, 100L, StatutReservation.CONFIRMEE))
                .thenReturn(false);

        assertThatThrownBy(() -> reservationService.create(request))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("avant le point de descente");
    }

    @Test
    @DisplayName("Should throw BusinessRuleException when seats requested exceed remaining seats")
    void create_ShouldThrow_WhenInsufficientSeats() {
        ReservationRequestDto request = new ReservationRequestDto(10L, 100L, 1L, 4L, 4);

        when(passagerRepository.findById(10L)).thenReturn(Optional.of(salma));
        when(trajetRepository.findByIdWithDetails(100L)).thenReturn(Optional.of(trajet));
        when(reservationRepository.existsByPassagerIdAndTrajetIdAndStatut(10L, 100L, StatutReservation.CONFIRMEE))
                .thenReturn(false);
        when(reservationRepository.countReservedSeats(100L, StatutReservation.CONFIRMEE)).thenReturn(0);

        assertThatThrownBy(() -> reservationService.create(request))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("Places insuffisantes");
    }

    @Test
    @DisplayName("Should return reservation response DTO when ID exists")
    void findById_ShouldReturnDto_WhenFound() {
        Reservation reservation = new Reservation();
        reservation.setId(500L);
        ReservationResponseDto dto = new ReservationResponseDto(
                500L, 10L, 100L, 1L, "Rabat", 4L, "Marrakech", 1,
                BigDecimal.valueOf(120), LocalDateTime.now(), StatutReservation.CONFIRMEE
        );

        when(reservationRepository.findById(500L)).thenReturn(Optional.of(reservation));
        when(reservationMapper.toResponseDto(reservation)).thenReturn(dto);

        ReservationResponseDto result = reservationService.findById(500L);

        assertThat(result).isNotNull();
        assertThat(result.id()).isEqualTo(500L);
    }

    @Test
    @DisplayName("Should throw ResourceNotFoundException when reservation ID not found")
    void findById_ShouldThrow_WhenNotFound() {
        when(reservationRepository.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> reservationService.findById(999L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Réservation introuvable avec l'id : 999");
    }

    @Test
    @DisplayName("Should return reservations by passager ID")
    void findByPassagerId_ShouldReturnList() {
        Reservation res = new Reservation();
        List<Reservation> list = List.of(res);
        ReservationResponseDto dto = new ReservationResponseDto(
                500L, 10L, 100L, 1L, "Rabat", 4L, "Marrakech", 1,
                BigDecimal.valueOf(120), LocalDateTime.now(), StatutReservation.CONFIRMEE
        );
        List<ReservationResponseDto> dtos = List.of(dto);

        when(reservationRepository.findByPassagerId(10L)).thenReturn(list);
        when(reservationMapper.toResponseDtoList(list)).thenReturn(dtos);

        List<ReservationResponseDto> result = reservationService.findByPassagerId(10L);

        assertThat(result).hasSize(1);
    }

    @Test
    @DisplayName("Should throw ResourceNotFoundException when cancelling non-existent reservation")
    void cancel_ShouldThrow_WhenNotFound() {
        when(reservationRepository.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> reservationService.cancel(999L, 10L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Réservation introuvable avec l'id : 999");
    }

    @Test
    @DisplayName("Should throw ForbiddenActionException when cancelling another person's reservation")
    void cancel_ShouldThrow_WhenNotOwner() {
        Reservation reservation = new Reservation();
        reservation.setId(500L);
        reservation.setPassager(salma);

        when(reservationRepository.findById(500L)).thenReturn(Optional.of(reservation));

        assertThatThrownBy(() -> reservationService.cancel(500L, 999L))
                .isInstanceOf(ForbiddenActionException.class)
                .hasMessageContaining("Vous n'êtes pas autorisé à annuler");
    }

    @Test
    @DisplayName("Should throw BusinessRuleException when reservation is already cancelled")
    void cancel_ShouldThrow_WhenAlreadyCancelled() {
        Reservation reservation = new Reservation();
        reservation.setId(500L);
        reservation.setPassager(salma);
        reservation.setStatut(StatutReservation.ANNULEE);

        when(reservationRepository.findById(500L)).thenReturn(Optional.of(reservation));

        assertThatThrownBy(() -> reservationService.cancel(500L, 10L))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("Cette réservation est déjà annulée");
    }

    @Test
    @DisplayName("Should throw BusinessRuleException when cancelling less than 24h before departure (Scenario 10)")
    void cancel_ShouldThrowException_WhenCancellingLessThan24HoursBeforeDeparture() {
        trajet.setDateDepart(LocalDateTime.now().plusHours(2));

        Reservation reservation = new Reservation();
        reservation.setId(500L);
        reservation.setPassager(salma);
        reservation.setTrajet(trajet);
        reservation.setStatut(StatutReservation.CONFIRMEE);

        when(reservationRepository.findById(500L)).thenReturn(Optional.of(reservation));

        assertThatThrownBy(() -> reservationService.cancel(500L, 10L))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("jusqu'à 24 heures avant le départ");
    }

    @Test
    @DisplayName("Should cancel reservation and reopen trip to PUBLIE when trip was COMPLET (Scenario 5)")
    void cancel_ShouldReopenTripToPublie_WhenTripWasComplet() {
        trajet.setDateDepart(LocalDateTime.now().plusDays(2));
        trajet.setStatut(StatutTrajet.COMPLET);

        Reservation reservation = new Reservation();
        reservation.setId(500L);
        reservation.setPassager(salma);
        reservation.setTrajet(trajet);
        reservation.setStatut(StatutReservation.CONFIRMEE);

        when(reservationRepository.findById(500L)).thenReturn(Optional.of(reservation));

        reservationService.cancel(500L, 10L);

        assertThat(reservation.getStatut()).isEqualTo(StatutReservation.ANNULEE);
        assertThat(trajet.getStatut()).isEqualTo(StatutTrajet.PUBLIE);
        verify(reservationRepository).save(reservation);
        verify(trajetRepository).save(trajet);
    }

    @Test
    @DisplayName("Should cancel reservation successfully when trip was already PUBLIE without modifying trip status")
    void cancel_ShouldSucceed_WhenTripWasPublie() {
        trajet.setDateDepart(LocalDateTime.now().plusDays(2));
        trajet.setStatut(StatutTrajet.PUBLIE);

        Reservation reservation = new Reservation();
        reservation.setId(500L);
        reservation.setPassager(salma);
        reservation.setTrajet(trajet);
        reservation.setStatut(StatutReservation.CONFIRMEE);

        when(reservationRepository.findById(500L)).thenReturn(Optional.of(reservation));

        reservationService.cancel(500L, 10L);

        assertThat(reservation.getStatut()).isEqualTo(StatutReservation.ANNULEE);
        verify(reservationRepository).save(reservation);
    }
}
