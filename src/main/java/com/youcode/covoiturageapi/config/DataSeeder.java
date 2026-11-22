package com.youcode.covoiturageapi.config;
import com.youcode.covoiturageapi.entity.*;
import com.youcode.covoiturageapi.enums.StatutReservation;
import com.youcode.covoiturageapi.enums.StatutTrajet;
import com.youcode.covoiturageapi.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Configuration;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

@Configuration
@RequiredArgsConstructor
@Slf4j
public class DataSeeder implements CommandLineRunner {

    private final ConducteurRepository conducteurRepository;
    private final PassagerRepository passagerRepository;
    private final VehiculeRepository vehiculeRepository;
    private final TrajetRepository trajetRepository;
    private final ReservationRepository reservationRepository;

    @Override
    public void run(String... args) {
        if (conducteurRepository.count() >= 5) {
            log.info("Base de données déjà initialisée avec au moins 5 enregistrements par table.");
            return;
        }

        log.info("Initialisation de la base de données avec le jeu d'essai (au moins 5 par table)...");

        // 1. Seed 5 Conducteurs
        Conducteur c1 = new Conducteur("PERMIS-001");
        c1.setNom("Alami"); c1.setPrenom("Hamid"); c1.setEmail("hamid@example.com"); c1.setTelephone("0611111111");

        Conducteur c2 = new Conducteur("PERMIS-002");
        c2.setNom("Bennani"); c2.setPrenom("Karim"); c2.setEmail("karim.driver@example.com"); c2.setTelephone("0622222222");

        Conducteur c3 = new Conducteur("PERMIS-003");
        c3.setNom("Chraibi"); c3.setPrenom("Omar"); c3.setEmail("omar@example.com"); c3.setTelephone("0633333333");

        Conducteur c4 = new Conducteur("PERMIS-004");
        c4.setNom("Daoudi"); c4.setPrenom("Youssef"); c4.setEmail("youssef@example.com"); c4.setTelephone("0644444444");

        Conducteur c5 = new Conducteur("PERMIS-005");
        c5.setNom("El Fassi"); c5.setPrenom("Mehdi"); c5.setEmail("mehdi@example.com"); c5.setTelephone("0655555555");

        conducteurRepository.saveAll(List.of(c1, c2, c3, c4, c5));

        // 2. Seed 5 Passagers
        Passager p1 = new Passager();
        p1.setNom("Zahiri"); p1.setPrenom("Salma"); p1.setEmail("salma@example.com"); p1.setTelephone("0666666661");

        Passager p2 = new Passager();
        p2.setNom("Idrissi"); p2.setPrenom("Imane"); p2.setEmail("imane@example.com"); p2.setTelephone("0666666662");

        Passager p3 = new Passager();
        p3.setNom("Kabbaj"); p3.setPrenom("Amina"); p3.setEmail("amina@example.com"); p3.setTelephone("0666666663");

        Passager p4 = new Passager();
        p4.setNom("Lahlou"); p4.setPrenom("Reda"); p4.setEmail("reda@example.com"); p4.setTelephone("0666666664");

        Passager p5 = new Passager();
        p5.setNom("Mansouri"); p5.setPrenom("Hassan"); p5.setEmail("hassan@example.com"); p5.setTelephone("0666666665");

        passagerRepository.saveAll(List.of(p1, p2, p3, p4, p5));

        // 3. Seed 5 Vehicules (capacity 1-8)
        Vehicule v1 = new Vehicule(null, "Dacia", "Logan", "12345-A-1", 4, "Gris", c1);
        Vehicule v2 = new Vehicule(null, "Renault", "Clio", "23456-B-2", 4, "Noir", c2);
        Vehicule v3 = new Vehicule(null, "Peugeot", "208", "34567-D-6", 4, "Blanc", c3);
        Vehicule v4 = new Vehicule(null, "Volkswagen", "Golf", "45678-E-10", 4, "Bleu", c4);
        Vehicule v5 = new Vehicule(null, "Toyota", "Yaris", "56789-F-26", 4, "Rouge", c5);

        vehiculeRepository.saveAll(List.of(v1, v2, v3, v4, v5));

        // 4. Seed 5 Trajets (with at least 2 PointArrets each)
        // Trajet 1: Hamid (Rabat -> Marrakech via Casa & Settat)
        Trajet t1 = new Trajet();
        t1.setConducteur(c1); t1.setVehicule(v1);
        t1.setVilleDepart("Rabat"); t1.setVilleArrivee("Marrakech");
        t1.setDateDepart(LocalDateTime.now().plusDays(3).withHour(17).withMinute(0));
        t1.setPlacesProposees(3); t1.setStatut(StatutTrajet.PUBLIE);
        t1.addPointArret(new PointArret(null, "Rabat", 0, LocalTime.of(17, 0), BigDecimal.ZERO, t1));
        t1.addPointArret(new PointArret(null, "Casablanca", 1, LocalTime.of(18, 15), BigDecimal.valueOf(40), t1));
        t1.addPointArret(new PointArret(null, "Settat", 2, LocalTime.of(19, 15), BigDecimal.valueOf(70), t1));
        t1.addPointArret(new PointArret(null, "Marrakech", 3, LocalTime.of(21, 30), BigDecimal.valueOf(120), t1));

        // Trajet 2: Tanger -> Casablanca (via Larache & Kenitra)
        Trajet t2 = new Trajet();
        t2.setConducteur(c2); t2.setVehicule(v2);
        t2.setVilleDepart("Tanger"); t2.setVilleArrivee("Casablanca");
        t2.setDateDepart(LocalDateTime.now().plusDays(4).withHour(8).withMinute(0));
        t2.setPlacesProposees(4); t2.setStatut(StatutTrajet.PUBLIE);
        t2.addPointArret(new PointArret(null, "Tanger", 0, LocalTime.of(8, 0), BigDecimal.ZERO, t2));
        t2.addPointArret(new PointArret(null, "Larache", 1, LocalTime.of(9, 0), BigDecimal.valueOf(30), t2));
        t2.addPointArret(new PointArret(null, "Kenitra", 2, LocalTime.of(10, 30), BigDecimal.valueOf(70), t2));
        t2.addPointArret(new PointArret(null, "Casablanca", 3, LocalTime.of(11, 45), BigDecimal.valueOf(100), t2));

        // Trajet 3: Fes -> Oujda (via Taza)
        Trajet t3 = new Trajet();
        t3.setConducteur(c3); t3.setVehicule(v3);
        t3.setVilleDepart("Fes"); t3.setVilleArrivee("Oujda");
        t3.setDateDepart(LocalDateTime.now().plusDays(2).withHour(14).withMinute(0));
        t3.setPlacesProposees(4); t3.setStatut(StatutTrajet.PUBLIE);
        t3.addPointArret(new PointArret(null, "Fes", 0, LocalTime.of(14, 0), BigDecimal.ZERO, t3));
        t3.addPointArret(new PointArret(null, "Taza", 1, LocalTime.of(15, 30), BigDecimal.valueOf(35), t3));
        t3.addPointArret(new PointArret(null, "Oujda", 2, LocalTime.of(18, 0), BigDecimal.valueOf(90), t3));

        // Trajet 4: Agadir -> Marrakech
        Trajet t4 = new Trajet();
        t4.setConducteur(c4); t4.setVehicule(v4);
        t4.setVilleDepart("Agadir"); t4.setVilleArrivee("Marrakech");
        t4.setDateDepart(LocalDateTime.now().plusDays(5).withHour(9).withMinute(30));
        t4.setPlacesProposees(3); t4.setStatut(StatutTrajet.PUBLIE);
        t4.addPointArret(new PointArret(null, "Agadir", 0, LocalTime.of(9, 30), BigDecimal.ZERO, t4));
        t4.addPointArret(new PointArret(null, "Marrakech", 1, LocalTime.of(12, 30), BigDecimal.valueOf(110), t4));

        // Trajet 5: Casablanca -> El Jadida
        Trajet t5 = new Trajet();
        t5.setConducteur(c5); t5.setVehicule(v5);
        t5.setVilleDepart("Casablanca"); t5.setVilleArrivee("El Jadida");
        t5.setDateDepart(LocalDateTime.now().plusDays(2).withHour(16).withMinute(0));
        t5.setPlacesProposees(4); t5.setStatut(StatutTrajet.PUBLIE);
        t5.addPointArret(new PointArret(null, "Casablanca", 0, LocalTime.of(16, 0), BigDecimal.ZERO, t5));
        t5.addPointArret(new PointArret(null, "El Jadida", 1, LocalTime.of(17, 30), BigDecimal.valueOf(40), t5));

        trajetRepository.saveAll(List.of(t1, t2, t3, t4, t5));

        // 5. Seed 5 Reservations
        // R1: Salma on Trajet 1 (Settat -> Marrakech)
        Reservation r1 = new Reservation(null, p1, t1, t1.getPointsArret().get(2), t1.getPointsArret().get(3),
                1, BigDecimal.valueOf(50), LocalDateTime.now().minusHours(5), StatutReservation.CONFIRMEE);

        // R2: Imane on Trajet 2 (Tanger -> Kenitra)
        Reservation r2 = new Reservation(null, p2, t2, t2.getPointsArret().get(0), t2.getPointsArret().get(2),
                1, BigDecimal.valueOf(70), LocalDateTime.now().minusHours(4), StatutReservation.CONFIRMEE);

        // R3: Amina on Trajet 3 (Fes -> Oujda)
        Reservation r3 = new Reservation(null, p3, t3, t3.getPointsArret().get(0), t3.getPointsArret().get(2),
                2, BigDecimal.valueOf(180), LocalDateTime.now().minusHours(3), StatutReservation.CONFIRMEE);

        // R4: Reda on Trajet 4 (Agadir -> Marrakech)
        Reservation r4 = new Reservation(null, p4, t4, t4.getPointsArret().get(0), t4.getPointsArret().get(1),
                1, BigDecimal.valueOf(110), LocalDateTime.now().minusHours(2), StatutReservation.CONFIRMEE);

        // R5: Hassan on Trajet 5 (Casablanca -> El Jadida)
        Reservation r5 = new Reservation(null, p5, t5, t5.getPointsArret().get(0), t5.getPointsArret().get(1),
                2, BigDecimal.valueOf(80), LocalDateTime.now().minusHours(1), StatutReservation.CONFIRMEE);

        reservationRepository.saveAll(List.of(r1, r2, r3, r4, r5));

        log.info("Jeu d'essai inséré avec succès ! 5 Conducteurs, 5 Passagers, 5 Véhicules, 5 Trajets, 15 Points d'arrêt, 5 Réservations.");
    }
}