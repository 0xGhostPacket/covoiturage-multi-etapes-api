package com.youcode.covoiturageapi.dto;

import com.youcode.covoiturageapi.entity.*;
import com.youcode.covoiturageapi.enums.StatutReservation;
import com.youcode.covoiturageapi.enums.StatutTrajet;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class DtoAndEntityTest {

    @Test
    @DisplayName("Verify DTO constructors and getters")
    void testDtos() {
        ConducteurRequestDto cReq = new ConducteurRequestDto("Nom", "Prenom", "email@test.com", "0600000000", "P123");
        assertThat(cReq.nom()).isEqualTo("Nom");
        assertThat(cReq.prenom()).isEqualTo("Prenom");
        assertThat(cReq.email()).isEqualTo("email@test.com");
        assertThat(cReq.telephone()).isEqualTo("0600000000");
        assertThat(cReq.numeroPermis()).isEqualTo("P123");

        ConducteurResponseDto cRes = new ConducteurResponseDto(1L, "Nom", "Prenom", "email@test.com", "0600000000", "P123");
        assertThat(cRes.id()).isEqualTo(1L);

        PassagerRequestDto pReq = new PassagerRequestDto("Nom", "Prenom", "passager@test.com", "0611111111");
        assertThat(pReq.nom()).isEqualTo("Nom");

        PassagerResponseDto pRes = new PassagerResponseDto(2L, "Nom", "Prenom", "passager@test.com", "0611111111");
        assertThat(pRes.id()).isEqualTo(2L);

        VehiculeRequestDto vReq = new VehiculeRequestDto(1L, "Dacia", "Logan", "12345-A-1", 4, "Gris");
        assertThat(vReq.capacite()).isEqualTo(4);

        VehiculeResponseDto vRes = new VehiculeResponseDto(10L, "Dacia", "Logan", "12345-A-1", "Gris", 4, 1L);
        assertThat(vRes.id()).isEqualTo(10L);

        PointArretRequestDto paReq = new PointArretRequestDto("Rabat", 0, LocalTime.of(8, 0), BigDecimal.ZERO);
        assertThat(paReq.ville()).isEqualTo("Rabat");

        PointArretResponseDto paRes = new PointArretResponseDto(1L, "Rabat", 0, LocalTime.of(8, 0), BigDecimal.ZERO);
        assertThat(paRes.id()).isEqualTo(1L);

        LocalDateTime now = LocalDateTime.now();
        TrajetRequestDto tReq = new TrajetRequestDto(1L, 10L, now, 3, List.of(paReq));
        assertThat(tReq.conducteurId()).isEqualTo(1L);

        TrajetResponseDto tRes = new TrajetResponseDto(100L, 1L, 10L, "Rabat", "Casa", now, 3, 2, StatutTrajet.PUBLIE, List.of(paRes));
        assertThat(tRes.id()).isEqualTo(100L);
        assertThat(tRes.placesRestantes()).isEqualTo(2);

        ReservationRequestDto rReq = new ReservationRequestDto(2L, 100L, 1L, 2L, 1);
        assertThat(rReq.passagerId()).isEqualTo(2L);

        ReservationResponseDto rRes = new ReservationResponseDto(500L, 2L, 100L, 1L, "Rabat", 2L, "Casa", 1, BigDecimal.valueOf(40), now, StatutReservation.CONFIRMEE);
        assertThat(rRes.id()).isEqualTo(500L);
    }

    @Test
    @DisplayName("Verify Entity methods and constructors")
    void testEntities() {
        Conducteur c = new Conducteur("PERMIS-1");
        c.setId(1L);
        c.setNom("Nom");
        c.setPrenom("Prenom");
        c.setEmail("c@test.com");
        c.setTelephone("0600000000");
        c.setNumeroPermis("PERMIS-2");
        assertThat(c.getId()).isEqualTo(1L);
        assertThat(c.getNumeroPermis()).isEqualTo("PERMIS-2");

        Passager p = new Passager();
        p.setId(2L);
        p.setNom("PNom");
        p.setPrenom("PPrenom");
        p.setEmail("p@test.com");
        p.setTelephone("0611111111");
        assertThat(p.getId()).isEqualTo(2L);

        Vehicule v = new Vehicule(10L, "Dacia", "Logan", "12345-A-1", 4, "Gris", c);
        assertThat(v.getId()).isEqualTo(10L);
        assertThat(v.getConducteur()).isEqualTo(c);
        v.setMarque("Renault");
        v.setModele("Clio");
        v.setImmatriculation("54321-B-2");
        v.setCapacite(5);
        v.setCouleur("Noir");
        assertThat(v.getMarque()).isEqualTo("Renault");

        Trajet t = new Trajet();
        t.setId(100L);
        t.setConducteur(c);
        t.setVehicule(v);
        t.setVilleDepart("Rabat");
        t.setVilleArrivee("Casa");
        t.setDateDepart(LocalDateTime.now().plusDays(1));
        t.setPlacesProposees(3);
        t.setStatut(StatutTrajet.PUBLIE);

        PointArret pa1 = new PointArret(1L, "Rabat", 0, LocalTime.of(8, 0), BigDecimal.ZERO, t);
        t.addPointArret(pa1);
        assertThat(t.getPointsArret()).contains(pa1);

        Reservation r = new Reservation(500L, p, t, pa1, pa1, 1, BigDecimal.valueOf(40), LocalDateTime.now(), StatutReservation.CONFIRMEE);
        assertThat(r.getId()).isEqualTo(500L);
        assertThat(r.getPassager()).isEqualTo(p);
        assertThat(r.getTrajet()).isEqualTo(t);
        r.setStatut(StatutReservation.ANNULEE);
        assertThat(r.getStatut()).isEqualTo(StatutReservation.ANNULEE);
    }
}
