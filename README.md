# 🚗 Covoiturage Multi-Étapes — REST API Backend

<div align="center">

![Covoiturage Hero Banner](assets/banner.png)

[![Java 21](https://img.shields.io/badge/Java-21-ED8B00?style=for-the-badge&logo=openjdk&logoColor=white)](https://openjdk.org/)
[![Spring Boot](https://img.shields.io/badge/Spring_Boot-3%2B-6DB33F?style=for-the-badge&logo=spring-boot&logoColor=white)](https://spring.io/projects/spring-boot)
[![PostgreSQL](https://img.shields.io/badge/PostgreSQL-16-316192?style=for-the-badge&logo=postgresql&logoColor=white)](https://www.postgresql.org/)
[![Docker](https://img.shields.io/badge/Docker_Compose-2496ED?style=for-the-badge&logo=docker&logoColor=white)](https://www.docker.com/)
[![MapStruct](https://img.shields.io/badge/MapStruct-1.5.5-orange?style=for-the-badge)](https://mapstruct.org/)
[![Bruno](https://img.shields.io/badge/Tested_with-Bruno-yellow?style=for-the-badge)](https://www.usebruno.com/)
[![License](https://img.shields.io/badge/License-MIT-green?style=for-the-badge)](LICENSE)

*An enterprise-grade, high-performance RESTful backend engineered for multi-stop intercity carpooling journeys with dynamic segment pricing, transactional seat management, and single-query JPQL route matching.*

[Features](#-key-features) • [Architecture](#-architecture--design-decisions) • [Validation Scenarios](#-the-11-validation-scenarios) • [Getting Started](#-getting-started) • [API Documentation](#-api-endpoints) • [Testing with Bruno](#-testing-with-bruno)

</div>

---

## 📌 Context & Project Overview

This platform enables drivers to publish journeys consisting of **multiple ordered intermediate stops** (e.g., *Rabat $\rightarrow$ Casablanca $\rightarrow$ Settat $\rightarrow$ Marrakech*). Passengers can search and reserve seats on any valid segment of the route (e.g., only *Casablanca $\rightarrow$ Settat*).

### The Mathematical Segment Pricing Engine
A **Segment** is not stored as a separate database entity—it is dynamically derived on the fly:
$$\text{Price}(\text{Pickup} \rightarrow \text{Dropoff}) = \text{PriceFromDeparture}(\text{Dropoff}) - \text{PriceFromDeparture}(\text{Pickup})$$
$$\text{Total Amount} = \text{Price}(\text{Segment}) \times \text{NumberOfSeats}$$

Remaining places and segment fares are **never persisted** in relational tables, eliminating data redundancy and race conditions.

---

## 🚀 Key Features

* **Strict Route Invariant Engine**: Enforces chronological arrival times ($T_0 < T_1 < \dots < T_n$), strictly ascending departure prices ($0.00 = P_0 < P_1 < \dots < P_n$), and unique stop cities.
* **Single-Query Multi-Stop JPQL Search**: Complex subquery-free JPQL query joining stop points twice (`pDepart.ordre < pArrivee.ordre`) with native pagination and sorting.
* **N+1 Query Prevention**: Zero lazy-loading waterfalls on trip details using customized `LEFT JOIN FETCH` JPQL queries.
* **Atomic State Machine**:
  * Automatic transitions: `PUBLIE` $\rightarrow$ `COMPLET` when capacity hits 0, and `COMPLET` $\rightarrow$ `PUBLIE` when a cancellation releases seats.
  * Manual transitions: Ending a trip (`TERMINE`) only permitted after scheduled departure.
  * Atomic Trip Cancellation: Driver trip cancellation cascades to cancel all confirmed reservations in a single `@Transactional` boundary.
* **24-Hour Passenger Cancellation Policy**: Rejection with HTTP 409 if a passenger attempts to cancel within 24 hours of departure.
* **RFC 7807 Standard Error Handling**: Centralized `@RestControllerAdvice` emitting standardized `ProblemDetail` JSON with timestamp, HTTP status, and instance path.
* **Immutable Records & Zero-Reflection Mapping**: Java `record` DTOs converted at compile time using **MapStruct**.

---

## 🏛️ Architecture & Design Decisions

### Layered Architecture

```
HTTP Clients (Bruno / Postman / Mobile / Web)
                      │
                      ▼
┌────────────────────────────────────────────────────────┐
│               REST Controller Layer                    │
│      @RestController • @Valid • ProblemDetail          │
└─────────────────────────┬──────────────────────────────┘
                          │ DTO Records
                          ▼
┌────────────────────────────────────────────────────────┐
│                  Service Layer                         │
│     @Service • @Transactional • SLF4J (INFO/WARN)     │
│   (Business Rules, Domain Validation & Calculations)   │
└─────────────┬────────────────────────────┬─────────────┘
              │ MapStruct                  │ Domain Entities
              ▼                            ▼
┌──────────────────────────┐  ┌──────────────────────────┐
│       Mappers            │  │     JPA Repository       │
│ Compile-time converters  │  │   Spring Data • JPQL     │
└──────────────────────────┘  └────────────┬─────────────┘
                                           │ SQL
                                           ▼
                              ┌──────────────────────────┐
                              │   PostgreSQL Database    │
                              │      Docker Compose      │
                              └──────────────────────────┘
```

### Domain Class Diagram

```mermaid
classDiagram
    direction TB

    class StatutTrajet {
        <<enumeration>>
        PUBLIE
        COMPLET
        TERMINE
        ANNULE
    }

    class StatutReservation {
        <<enumeration>>
        CONFIRMEE
        ANNULEE
    }

    class Personne {
        <<abstract>>
        +Long id
        +String nom
        +String prenom
        +String email
        +String telephone
    }

    class Conducteur {
        +String numeroPermis
    }

    class Passager {
    }

    class Vehicule {
        +Long id
        +String marque
        +String modele
        +String immatriculation
        +String couleur
        +Integer capacite
    }

    class Trajet {
        +Long id
        +String villeDepart
        +String villeArrivee
        +LocalDateTime dateDepart
        +Integer placesProposees
        +StatutTrajet statut
    }

    class PointArret {
        +Long id
        +String ville
        +Integer ordre
        +LocalTime heurePassage
        +BigDecimal prixDepuisDepart
    }

    class Reservation {
        +Long id
        +Integer nombrePlaces
        +BigDecimal montantTotal
        +LocalDateTime dateReservation
        +StatutReservation statut
    }

    Personne <|-- Conducteur : @MappedSuperclass
    Personne <|-- Passager : @MappedSuperclass

    Conducteur "1" --> "0..*" Vehicule : owns
    Conducteur "1" --> "0..*" Trajet : proposes
    Passager "1" --> "0..*" Reservation : books
    Vehicule "1" <-- "0..*" Trajet : uses
    Trajet "1" *-- "2..*" PointArret : Composition (ordered)
    Trajet "1" <-- "0..*" Reservation : concerns
    Reservation "0..*" --> "1" PointArret : pointMontee
    Reservation "0..*" --> "1" PointArret : pointDescente
```

---

## 🧪 The 11 Validation Scenarios

The test suite and business logic satisfy all 11 evaluation test matrices:

| # | Validation Scenario | Expected Result | Verified By |
| :-: | :--- | :--- | :--- |
| **1** | Salma reserves 1 seat Settat $\rightarrow$ Marrakech | `201 Created` ; Amount: 50 DH ; 2 remaining seats | Unit Test & Bruno |
| **2** | Karim searches Settat $\rightarrow$ Casablanca (backward direction) | `200 OK` ; Trip excluded from results | Unit Test & Bruno |
| **3** | Karim reserves 2 seats Casablanca $\rightarrow$ Marrakech | `201 Created` ; Amount: 160 DH ; Trajet becomes `COMPLET` | Unit Test & Bruno |
| **4** | Imane attempts to reserve 1 seat on a `COMPLET` trip | `409 Conflict` ; Refused: trip is full | Unit Test & Bruno |
| **5** | Karim cancels his reservation 3 days before departure | `204 No Content` ; Trajet switches back to `PUBLIE` | Unit Test & Bruno |
| **6** | Imane attempts to reserve with pickup stop after drop-off stop | `400 Bad Request` ; Boarding after drop-off rejected | Unit Test & Bruno |
| **7** | Hamid proposes 5 seats in a car with capacity 4 | `400 Bad Request` ; Exceeds max vehicle capacity | Unit Test & Bruno |
| **8** | Hamid attempts to publish a trip with another driver's vehicle | `403 Forbidden` ; Ownership mismatch | Unit Test & Bruno |
| **9** | Hamid attempts to terminate a trip before scheduled departure | `409 Conflict` ; Departure time has not passed | Unit Test & Bruno |
| **10** | Salma attempts to cancel 2 hours before departure | `409 Conflict` ; 24-hour cancellation window exceeded | Unit Test & Bruno |
| **11** | Hamid cancels a trip that has active bookings | `200 OK` ; Trajet and all bookings cancelled atomically | Unit Test & Bruno |

---

## ⚡ Getting Started

### Prerequisites
* **Java 21+** (OpenJDK or Oracle)
* **Docker & Docker Compose**
* **Maven 3.9+** (or use included `./mvnw`)

### 1. Clone the repository
```bash
git clone https://github.com/your-username/covoiturage-api.git
cd covoiturage-api
```

### 2. Launch PostgreSQL with Docker
```bash
docker compose up -d
```
*Port `5432` will be exposed. Credentials configured in `docker-compose.yml`.*

### 3. Build & Run
```bash
mvn clean install
mvn spring-boot:run
```

The application boots on `http://localhost:8080`.

> **Automated Seed Data**: On initial startup, `DataSeeder.java` automatically populates the database with **at least 5 records per table** (5 Drivers, 5 Passengers, 5 Vehicles, 5 Multi-Stop Trips, 15 Stop Points, and 5 Active Bookings).

---

## 📡 API Endpoints

### 🚘 Drivers (`/api/v1/conducteurs`)
* `POST /api/v1/conducteurs` — Register driver
* `GET /api/v1/conducteurs/{id}` — Get driver profile
* `GET /api/v1/conducteurs?search={query}` — Search drivers by name or email
* `PUT /api/v1/conducteurs/{id}` — Update driver profile

### 🧑 Passengers (`/api/v1/passagers`)
* `POST /api/v1/passagers` — Register passenger
* `GET /api/v1/passagers/{id}` — Get passenger profile
* `GET /api/v1/passagers?email={email}` — Search passenger by email
* `PUT /api/v1/passagers/{id}` — Update passenger profile

### 🚗 Vehicles (`/api/v1/vehicules`)
* `POST /api/v1/vehicules` — Register vehicle (capacity 1 to 8, linked to driver)
* `GET /api/v1/vehicules/{id}` — Get vehicle details
* `GET /api/v1/vehicules/conducteur/{conducteurId}` — List all vehicles owned by a driver
* `PUT /api/v1/vehicules/{id}` — Update vehicle
* `DELETE /api/v1/vehicules/{id}` — Delete vehicle (only if unused in trips)

### 🛣️ Trips (`/api/v1/trajets`)
* `POST /api/v1/trajets` — Publish multi-stop trip with route invariants
* `GET /api/v1/trajets/{id}` — Get trip details with stop points (single-query JOIN FETCH)
* `GET /api/v1/trajets` — List all trips
* `GET /api/v1/trajets/search?depart={city}&arrivee={city}&date=YYYY-MM-DD` — Multi-stop search with pagination
* `PATCH /api/v1/trajets/{id}/terminer` — Terminate trip (after departure only)
* `PATCH /api/v1/trajets/{id}/annuler` — Cancel trip and all confirmed bookings

### 🎫 Bookings (`/api/v1/reservations`)
* `POST /api/v1/reservations` — Reserve seats on a segment (triggers price calc & auto-status)
* `GET /api/v1/reservations/{id}` — Get booking details
* `GET /api/v1/reservations/passager/{passagerId}` — Get passenger booking history
* `DELETE /api/v1/reservations/{id}?passagerId={id}` — Cancel booking (up to 24h before departure)

---

## 🐶 Testing with Bruno

A dedicated **Bruno** collection is included in the `/bruno` folder to run and verify every endpoint and validation scenario:

1. Download and install [Bruno](https://www.usebruno.com/).
2. Open Bruno $\rightarrow$ **Open Collection**.
3. Select the `bruno/` directory inside this repository.
4. Set the environment variable:
   * `baseUrl`: `http://localhost:8080`
5. Execute requests sequentially to reproduce the 11 validation scenarios!

---

## 🛡️ Automated Unit Testing

Run the full JUnit 5 + Mockito + AssertJ test suite:
```bash
mvn test
```

```
[INFO] Running com.youcode.covoiturageapi.service.TrajetServiceImplTest
[INFO] Tests run: 4, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 0.985 s
[INFO] Running com.youcode.covoiturageapi.service.ReservationServiceImplTest
[INFO] Tests run: 4, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 0.214 s
[INFO] 
[INFO] Results:
[INFO] 
[INFO] Tests run: 8, Failures: 0, Errors: 0, Skipped: 0
[INFO] BUILD SUCCESS
```

---

## 👨‍💻 Author

* **Developer**: Hamza Annane.
* **Academic Context**: Multi-Stop Carpooling Platform Capstone Project — YouCode / Simplon Maghreb.
