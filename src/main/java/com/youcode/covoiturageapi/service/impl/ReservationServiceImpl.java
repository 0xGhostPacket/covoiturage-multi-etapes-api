package com.youcode.covoiturageapi.service.impl;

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
import com.youcode.covoiturageapi.service.ReservationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Service
@Slf4j
@RequiredArgsConstructor
public class ReservationServiceImpl implements ReservationService {

    private final ReservationRepository reservationRepository;
    private final TrajetRepository trajetRepository;
    private final PassagerRepository passagerRepository;
    private final ReservationMapper reservationMapper;

    // ─────────────────────────────────────────────────────────────
    // 1. CREATE RESERVATION (SCENARIOS 1, 3, 4, 6)
    // ─────────────────────────────────────────────────────────────
    @Override
    @Transactional
    public ReservationResponseDto create(ReservationRequestDto requestDto) {

        // Step 1: Verify passenger exists
        Passager passager = passagerRepository.findById(requestDto.passagerId())
                .orElseThrow(() -> new ResourceNotFoundException("Passager introuvable avec l'id : " + requestDto.passagerId()));

        // Step 2: Verify trip exists with all its stop points
        Trajet trajet = trajetRepository.findByIdWithDetails(requestDto.trajetId())
                .orElseThrow(() -> new ResourceNotFoundException("Trajet introuvable avec l'id : " + requestDto.trajetId()));

        // Step 3: SCENARIO 4 - Trip must be PUBLIE
        if (trajet.getStatut() != StatutTrajet.PUBLIE) {
            log.warn("Réservation refusée: Le trajet #{} n'est pas ouvert à la réservation (statut : {})", trajet.getId(), trajet.getStatut());
            throw new BusinessRuleException("Ce trajet n'est pas ouvert à la réservation (statut actuel : " + trajet.getStatut() + ")");
        }

        // Step 4: Duplicate reservation check
        if (reservationRepository.existsByPassagerIdAndTrajetIdAndStatut(passager.getId(), trajet.getId(), StatutReservation.CONFIRMEE)) {
            throw new BusinessRuleException("Vous avez déjà une réservation confirmée sur ce trajet");
        }

        // Step 5: Find boarding point and drop-off point among the trip's stops
        PointArret pointMontee = findPointInTrajet(trajet, requestDto.pointMonteeId(), "Point de montée introuvable dans ce trajet");
        PointArret pointDescente = findPointInTrajet(trajet, requestDto.pointDescenteId(), "Point de descente introuvable dans ce trajet");

        // Step 6: SCENARIO 6 - Boarding must be strictly before drop-off (ordreMontee < ordreDescente)
        if (pointMontee.getOrdre() >= pointDescente.getOrdre()) {
            throw new BusinessRuleException("Le point de montée doit être avant le point de descente sur le parcours");
        }

        // Step 7: Available seats check
        Integer reservedSeats = reservationRepository.countReservedSeats(trajet.getId(), StatutReservation.CONFIRMEE);
        int placesRestantes = trajet.getPlacesProposees() - reservedSeats;

        if (placesRestantes < requestDto.nombrePlaces()) {
            log.warn("Réservation refusée: Places insuffisantes sur le trajet #{}. Demandées={}, Restantes={}",
                    trajet.getId(), requestDto.nombrePlaces(), placesRestantes);
            throw new BusinessRuleException("Places insuffisantes. Places restantes : " + placesRestantes);
        }

        // Step 8: Calculate total price: (prixDescente - prixMontee) * nbPlaces
        BigDecimal prixUnitaire = pointDescente.getPrixDepuisDepart().subtract(pointMontee.getPrixDepuisDepart());
        BigDecimal montantTotal = prixUnitaire.multiply(BigDecimal.valueOf(requestDto.nombrePlaces()));

        // Step 9: Build and save Reservation
        Reservation reservation = new Reservation();
        reservation.setPassager(passager);
        reservation.setTrajet(trajet);
        reservation.setPointMontee(pointMontee);
        reservation.setPointDescente(pointDescente);
        reservation.setNombrePlaces(requestDto.nombrePlaces());
        reservation.setMontantTotal(montantTotal);
        reservation.setDateReservation(LocalDateTime.now());
        reservation.setStatut(StatutReservation.CONFIRMEE);

        Reservation savedReservation = reservationRepository.save(reservation);
        log.info("Réservation créée avec succès : ID={}, Montant={} DH", savedReservation.getId(), montantTotal);

        // Step 10: SCENARIO 3 - Auto-transition to COMPLET if 0 seats remain
        int newPlacesRestantes = placesRestantes - requestDto.nombrePlaces();
        if (newPlacesRestantes == 0) {
            trajet.setStatut(StatutTrajet.COMPLET);
            trajetRepository.save(trajet);
            log.info("Le trajet #{} est maintenant COMPLET", trajet.getId());
        }

        return reservationMapper.toResponseDto(savedReservation);
    }

    // ─────────────────────────────────────────────────────────────
    // 2. FIND BY ID
    // ─────────────────────────────────────────────────────────────
    @Override
    @Transactional(readOnly = true)
    public ReservationResponseDto findById(Long id) {
        Reservation reservation = reservationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Réservation introuvable avec l'id : " + id));

        return reservationMapper.toResponseDto(reservation);
    }

    // ─────────────────────────────────────────────────────────────
    // 3. BOOKING HISTORY OF A PASSENGER
    // ─────────────────────────────────────────────────────────────
    @Override
    @Transactional(readOnly = true)
    public List<ReservationResponseDto> findByPassagerId(Long passagerId) {
        return reservationMapper.toResponseDtoList(reservationRepository.findByPassagerId(passagerId));
    }

    // ─────────────────────────────────────────────────────────────
    // 4. CANCEL RESERVATION (SCENARIOS 5, 10)
    // ─────────────────────────────────────────────────────────────
    @Override
    @Transactional
    public void cancel(Long id, Long passagerId) {
        Reservation reservation = reservationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Réservation introuvable avec l'id : " + id));

        // Security check: passenger can only cancel their own reservation
        if (!reservation.getPassager().getId().equals(passagerId)) {
            throw new ForbiddenActionException("Vous n'êtes pas autorisé à annuler cette réservation");
        }

        if (reservation.getStatut() == StatutReservation.ANNULEE) {
            throw new BusinessRuleException("Cette réservation est déjà annulée");
        }

        Trajet trajet = reservation.getTrajet();

        // SCENARIO 10: Cancellation deadline check (must be at least 24h before departure!)
        LocalDateTime deadline = trajet.getDateDepart().minusHours(24);
        if (LocalDateTime.now().isAfter(deadline)) {
            log.warn("Annulation refusée pour réservation #{}: délai de 24h dépassé", id);
            throw new BusinessRuleException("Une réservation ne peut être annulée que jusqu'à 24 heures avant le départ");
        }

        // Mark reservation as ANNULEE
        reservation.setStatut(StatutReservation.ANNULEE);
        reservationRepository.save(reservation);
        log.info("Réservation #{} annulée avec succès", id);

        // SCENARIO 5: Auto-transition COMPLET -> PUBLIE because a seat freed up!
        if (trajet.getStatut() == StatutTrajet.COMPLET) {
            trajet.setStatut(StatutTrajet.PUBLIE);
            trajetRepository.save(trajet);
            log.info("Le trajet #{} redevient PUBLIÉ", trajet.getId());
        }
    }

    // Helper: find stop point within the trip's stops list
    private PointArret findPointInTrajet(Trajet trajet, Long pointId, String errorMessage) {
        return trajet.getPointsArret().stream()
                .filter(p -> p.getId().equals(pointId))
                .findFirst()
                .orElseThrow(() -> new BusinessRuleException(errorMessage));
    }
}