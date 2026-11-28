package com.youcode.covoiturageapi.mapper;

import com.youcode.covoiturageapi.dto.*;
import com.youcode.covoiturageapi.entity.*;
import com.youcode.covoiturageapi.enums.StatutReservation;
import com.youcode.covoiturageapi.enums.StatutTrajet;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class MapperTest {

    private ConducteurMapper conducteurMapper;
    private PassagerMapper passagerMapper;
    private PointArretMapper pointArretMapper;
    private VehiculeMapper vehiculeMapper;
    private ReservationMapper reservationMapper;
    private TrajetMapper trajetMapper;

    @BeforeEach
    void setUp() {
        conducteurMapper = new ConducteurMapperImpl();
        passagerMapper = new PassagerMapperImpl();
        pointArretMapper = new PointArretMapperImpl();
        vehiculeMapper = new VehiculeMapperImpl();
        reservationMapper = new ReservationMapperImpl();

        TrajetMapperImpl trajetMapperImpl = new TrajetMapperImpl();
        ReflectionTestUtils.setField(trajetMapperImpl, "pointArretMapper", pointArretMapper);
        trajetMapper = trajetMapperImpl;
    }

    @Test
    @DisplayName("ConducteurMapper mappings and null handling")
    void testConducteurMapper() {
        assertThat(conducteurMapper.toEntity(null)).isNull();
        assertThat(conducteurMapper.toResponseDto(null)).isNull();
        assertThat(conducteurMapper.toResponseDtoList(null)).isNull();

        ConducteurRequestDto req = new ConducteurRequestDto("Alami", "Hamid", "hamid@example.com", "0611111111", "PERMIS-123");
        Conducteur entity = conducteurMapper.toEntity(req);
        assertThat(entity).isNotNull();
        assertThat(entity.getNom()).isEqualTo("Alami");
        assertThat(entity.getNumeroPermis()).isEqualTo("PERMIS-123");

        entity.setId(1L);
        ConducteurResponseDto res = conducteurMapper.toResponseDto(entity);
        assertThat(res).isNotNull();
        assertThat(res.id()).isEqualTo(1L);
        assertThat(res.email()).isEqualTo("hamid@example.com");

        List<ConducteurResponseDto> list = conducteurMapper.toResponseDtoList(List.of(entity));
        assertThat(list).hasSize(1);
    }

    @Test
    @DisplayName("PassagerMapper mappings and null handling")
    void testPassagerMapper() {
        assertThat(passagerMapper.toEntity(null)).isNull();
        assertThat(passagerMapper.toResponseDto(null)).isNull();
        assertThat(passagerMapper.toResponseDtoList(null)).isNull();

        PassagerRequestDto req = new PassagerRequestDto("Zahiri", "Salma", "salma@example.com", "0666666661");
        Passager entity = passagerMapper.toEntity(req);
        assertThat(entity).isNotNull();
        assertThat(entity.getNom()).isEqualTo("Zahiri");

        entity.setId(2L);
        PassagerResponseDto res = passagerMapper.toResponseDto(entity);
        assertThat(res).isNotNull();
        assertThat(res.id()).isEqualTo(2L);

        List<PassagerResponseDto> list = passagerMapper.toResponseDtoList(List.of(entity));
        assertThat(list).hasSize(1);
    }

    @Test
    @DisplayName("PointArretMapper mappings and null handling")
    void testPointArretMapper() {
        assertThat(pointArretMapper.toEntity(null)).isNull();
        assertThat(pointArretMapper.toResponseDto(null)).isNull();
        assertThat(pointArretMapper.toResponseDtoList(null)).isNull();

        PointArretRequestDto req = new PointArretRequestDto("Rabat", 0, LocalTime.of(17, 0), BigDecimal.ZERO);
        PointArret entity = pointArretMapper.toEntity(req);
        assertThat(entity).isNotNull();
        assertThat(entity.getVille()).isEqualTo("Rabat");

        entity.setId(10L);
        PointArretResponseDto res = pointArretMapper.toResponseDto(entity);
        assertThat(res).isNotNull();
        assertThat(res.id()).isEqualTo(10L);

        List<PointArretResponseDto> list = pointArretMapper.toResponseDtoList(List.of(entity));
        assertThat(list).hasSize(1);
    }

    @Test
    @DisplayName("VehiculeMapper mappings and null handling")
    void testVehiculeMapper() {
        assertThat(vehiculeMapper.toEntity(null)).isNull();
        assertThat(vehiculeMapper.toResponseDto(null)).isNull();
        assertThat(vehiculeMapper.toResponseDtoList(null)).isNull();

        VehiculeRequestDto req = new VehiculeRequestDto(1L, "Dacia", "Logan", "12345-A-1", 4, "Gris");
        Vehicule entity = vehiculeMapper.toEntity(req);
        assertThat(entity).isNotNull();
        assertThat(entity.getMarque()).isEqualTo("Dacia");

        entity.setId(20L);
        Conducteur c = new Conducteur();
        c.setId(1L);
        entity.setConducteur(c);

        VehiculeResponseDto res = vehiculeMapper.toResponseDto(entity);
        assertThat(res).isNotNull();
        assertThat(res.id()).isEqualTo(20L);
        assertThat(res.conducteurId()).isEqualTo(1L);

        // Also test when conducteur is null
        entity.setConducteur(null);
        VehiculeResponseDto resNoCond = vehiculeMapper.toResponseDto(entity);
        assertThat(resNoCond.conducteurId()).isNull();

        List<VehiculeResponseDto> list = vehiculeMapper.toResponseDtoList(List.of(entity));
        assertThat(list).hasSize(1);
    }

    @Test
    @DisplayName("ReservationMapper mappings and null handling")
    void testReservationMapper() {
        assertThat(reservationMapper.toResponseDto(null)).isNull();
        assertThat(reservationMapper.toResponseDtoList(null)).isNull();

        Passager p = new Passager();
        p.setId(5L);

        Trajet t = new Trajet();
        t.setId(50L);

        PointArret m = new PointArret(1L, "Rabat", 0, LocalTime.of(8, 0), BigDecimal.ZERO, t);
        PointArret d = new PointArret(2L, "Casablanca", 1, LocalTime.of(9, 0), BigDecimal.valueOf(40), t);

        Reservation r = new Reservation(100L, p, t, m, d, 2, BigDecimal.valueOf(80), LocalDateTime.now(), StatutReservation.CONFIRMEE);

        ReservationResponseDto res = reservationMapper.toResponseDto(r);
        assertThat(res).isNotNull();
        assertThat(res.id()).isEqualTo(100L);
        assertThat(res.passagerId()).isEqualTo(5L);
        assertThat(res.trajetId()).isEqualTo(50L);
        assertThat(res.pointMonteeId()).isEqualTo(1L);
        assertThat(res.villeMontee()).isEqualTo("Rabat");
        assertThat(res.pointDescenteId()).isEqualTo(2L);
        assertThat(res.villeDescente()).isEqualTo("Casablanca");

        // Null nested properties
        Reservation rNullNested = new Reservation();
        ReservationResponseDto resNullNested = reservationMapper.toResponseDto(rNullNested);
        assertThat(resNullNested.passagerId()).isNull();
        assertThat(resNullNested.trajetId()).isNull();
        assertThat(resNullNested.pointMonteeId()).isNull();
        assertThat(resNullNested.villeMontee()).isNull();
        assertThat(resNullNested.pointDescenteId()).isNull();
        assertThat(resNullNested.villeDescente()).isNull();

        List<ReservationResponseDto> list = reservationMapper.toResponseDtoList(List.of(r));
        assertThat(list).hasSize(1);
    }

    @Test
    @DisplayName("TrajetMapper mappings and null handling")
    void testTrajetMapper() {
        assertThat(trajetMapper.toResponseDto(null)).isNull();
        assertThat(trajetMapper.toResponseDtoList(null)).isNull();

        Conducteur c = new Conducteur();
        c.setId(1L);

        Vehicule v = new Vehicule();
        v.setId(2L);

        Trajet t = new Trajet();
        t.setId(10L);
        t.setConducteur(c);
        t.setVehicule(v);
        t.setVilleDepart("Rabat");
        t.setVilleArrivee("Casablanca");
        t.setDateDepart(LocalDateTime.now().plusDays(1));
        t.setPlacesProposees(3);
        t.setStatut(StatutTrajet.PUBLIE);

        PointArret p1 = new PointArret(1L, "Rabat", 0, LocalTime.of(8, 0), BigDecimal.ZERO, t);
        PointArret p2 = new PointArret(2L, "Casablanca", 1, LocalTime.of(9, 0), BigDecimal.valueOf(40), t);
        t.setPointsArret(new ArrayList<>(List.of(p1, p2)));

        TrajetResponseDto res = trajetMapper.toResponseDto(t);
        assertThat(res).isNotNull();
        assertThat(res.id()).isEqualTo(10L);
        assertThat(res.conducteurId()).isEqualTo(1L);
        assertThat(res.vehiculeId()).isEqualTo(2L);
        assertThat(res.pointsArret()).hasSize(2);

        // Null nested properties
        Trajet tNullNested = new Trajet();
        TrajetResponseDto resNullNested = trajetMapper.toResponseDto(tNullNested);
        assertThat(resNullNested.conducteurId()).isNull();
        assertThat(resNullNested.vehiculeId()).isNull();

        List<TrajetResponseDto> list = trajetMapper.toResponseDtoList(List.of(t));
        assertThat(list).hasSize(1);
    }
}
