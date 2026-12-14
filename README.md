# RideRadar: Indian Cab Fare Comparison Web Platform

[![Java](https://img.shields.io/badge/Java-17%2B-ED8B00?logo=openjdk&logoColor=white)](https://www.oracle.com/java/)
[![Maven](https://img.shields.io/badge/Maven-3.9-C71A36?logo=apachemaven&logoColor=white)](https://maven.apache.org/)
[![MySQL](https://img.shields.io/badge/MySQL-8.0-4479A1?logo=mysql&logoColor=white)](https://www.mysql.com/)
[![License](https://img.shields.io/badge/Course-25CSE0202--CE3-blue)](#)

> **BE CSE 3rd Semester (Batch 2025) — Programming in Java (25CSE0202)**  
> **Continuous Evaluation 3 (CE3) — Project Milestone (25 Marks)**

---

## 1. Problem Statement (3 Marks)
In urban Indian centers (Delhi-NCR, Bengaluru, Mumbai, Hyderabad), millions of commuters rely on ride-hailing services like **Uber**, **Ola**, and **Rapido**. However, users constantly face:
1. **Dynamic & Unpredictable Surge Pricing:** High multiplier rates during morning/evening rush hours without upfront comparison.
2. **App-Hopping Inefficiency:** Manually checking 3–4 apps before booking leads to lost time, higher fares, and missed peak slots.
3. **Multi-Tier Confusion:** Lack of transparent side-by-side comparison across vehicle categories (Bike Taxi, Auto Rickshaw, Economy Mini/Go, and Premium Sedans).

**RideRadar** provides a centralized, transparent platform that estimates, aggregates, and ranks ride options across Indian cab providers, empowering users to make the most cost-effective and timely commute decisions.

---

## 2. Project Objectives & Scope (2 Marks)

### Objectives
- **Multi-Provider Comparison Engine:** Calculate realistic fare estimates for Uber, Ola, and Rapido based on distance, duration, category multipliers, and peak-hour surge pricing.
- **Pure Java Embedded Web Server:** Serve both static assets and REST API endpoints using Java 17 standard built-in `com.sun.net.httpserver.HttpServer` (zero Spring Boot or heavy web frameworks).
- **Relational JDBC Persistence:** Maintain relational tables (`users`, `ride_providers`, `ride_searches`, `fare_estimates`, `favourite_routes`) in MySQL using secure environment configurations.
- **Smart Recommendations:** Automatically compute commuter savings and assign actionable badges (**"Cheapest"**, **"Fastest"**, **"Popular Choice"**).

### Realistic Scope Boundaries
- **In Scope:** Algorithmic fare calculation, peak surge detection, vehicle category filtering, comparison rankings, user registration/login with BCrypt hashing, search history persistence, and simulated deep-link booking.
- **Out of Scope:** Actual financial payment processing, real-time vehicle GPS dispatching, and driver-side management.

---

## 3. Project Design & Layered Architecture (9 Marks)

RideRadar is built using the industry-standard **Layered Architecture (N-Tier)**:

```
┌────────────────────────────────────────────────────────────────────────┐
│                        PRESENTATION LAYER (Web UI)                     │
│           HTML5 (index.html) + CSS3 (style.css) + Vanilla JS (app.js)  │
└───────────────────────────────────┬────────────────────────────────────┘
                                    │ HTTP JSON (Fetch API)
                                    ▼
┌────────────────────────────────────────────────────────────────────────┐
│                  CONTROLLER / SERVER LAYER (Native Java)               │
│          com.rideradar.server.RideRadarHttpServer (Port 8081)          │
│   ├── /api/compare        ──> Real-time fare calculation               │
│   ├── /api/providers      ──> Active Indian cab providers              │
│   ├── /api/history        ──> Past route queries                       │
│   └── /api/auth/*         ──> Registration & Login                     │
└───────────────────────────────────┬────────────────────────────────────┘
                                    │
                                    ▼
┌────────────────────────────────────────────────────────────────────────┐
│                             SERVICE LAYER                              │
│       FareService.java | UserService.java | FareCalculatorFactory      │
│   ├── FareCalculators: UberFareCalculator, OlaFareCalculator,          │
│   │                    RapidoFareCalculator                            │
│   └── Comparators: FarePriceComparator, FareDurationComparator         │
└───────────────────────────────────┬────────────────────────────────────┘
                                    │
                                    ▼
┌────────────────────────────────────────────────────────────────────────┐
│                           DATA ACCESS LAYER (DAO)                      │
│       FareDAO.java | ProviderDAO.java | SearchDAO.java | UserDAO.java  │
│               (JDBC PreparedStatements & Connection Pooling)           │
└───────────────────────────────────┬────────────────────────────────────┘
                                    │
                                    ▼
┌────────────────────────────────────────────────────────────────────────┐
│                         PERSISTENCE LAYER (MySQL)                      │
│   Database: rideradar_db                                               │
│   Tables: users, ride_providers, ride_searches, fare_estimates         │
└────────────────────────────────────────────────────────────────────────┘
```

---

## 4. Integration of Java Course Concepts (6 Marks)

| Java Course Concept | How It Is Implemented in RideRadar | Source File Reference |
| :--- | :--- | :--- |
| **Object-Oriented Programming (OOP)** | Encapsulation in POJOs (`FareEstimate`, `User`), Abstraction via `FareCalculator` interface, Polymorphic strategies for Uber, Ola, and Rapido. | `FareCalculator.java`<br>`UberFareCalculator.java` |
| **Collections Framework** | Extensive use of `List<FareEstimate>`, `Map<String, Object>`, and generic collection utilities. | `FareService.java` |
| **Custom Comparators** | Custom implementations of `java.util.Comparator<FareEstimate>` to sort results by price, ETA duration, and surge multiplier. | `FarePriceComparator.java`<br>`FareDurationComparator.java` |
| **Exception Handling** | Custom checked and unchecked exception hierarchy (`RideRadarException`, `ValidationException`, `DatabaseException`) with `try-with-resources`. | `com.rideradar.exception.*` |
| **JDBC Database Connectivity** | `DriverManager`, `PreparedStatement` (SQL injection prevention), `ResultSet` iteration, and transaction isolation. | `DBConnection.java`<br>`FareDAO.java` |
| **Multithreading / Concurrency** | `HttpServer.setExecutor(Executors.newFixedThreadPool(10))` handling simultaneous web requests across multiple threads. | `RideRadarHttpServer.java` |

---

## 5. Database Schema Details

RideRadar strictly reuses the specified database schema:

```sql
-- 1. Users
CREATE TABLE users (
    user_id INT AUTO_INCREMENT PRIMARY KEY,
    full_name VARCHAR(100) NOT NULL,
    email VARCHAR(120) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    phone VARCHAR(20),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- 2. Ride Providers
CREATE TABLE ride_providers (
    provider_id INT AUTO_INCREMENT PRIMARY KEY,
    provider_name VARCHAR(50) NOT NULL UNIQUE,
    rating DECIMAL(2,1) DEFAULT 4.2,
    base_fare DECIMAL(6,2) DEFAULT 30.00,
    per_km_rate DECIMAL(6,2) DEFAULT 12.50,
    per_min_rate DECIMAL(6,2) DEFAULT 2.00,
    is_active BOOLEAN DEFAULT TRUE
);

-- 3. Ride Searches
CREATE TABLE ride_searches (
    search_id INT AUTO_INCREMENT PRIMARY KEY,
    user_id INT NULL,
    pickup_location VARCHAR(255) NOT NULL,
    drop_location VARCHAR(255) NOT NULL,
    distance_km DECIMAL(6,2) NOT NULL,
    estimated_duration_min INT NOT NULL,
    vehicle_type VARCHAR(50) NOT NULL DEFAULT 'ALL',
    search_timestamp TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (user_id) REFERENCES users(user_id) ON DELETE SET NULL
);

-- 4. Fare Estimates
CREATE TABLE fare_estimates (
    estimate_id INT AUTO_INCREMENT PRIMARY KEY,
    search_id INT NOT NULL,
    provider_id INT NOT NULL,
    vehicle_type VARCHAR(50) DEFAULT 'CAB_ECONOMY',
    base_fare DECIMAL(8,2) NOT NULL,
    surge_multiplier DECIMAL(4,2) DEFAULT 1.00,
    total_fare DECIMAL(8,2) NOT NULL,
    estimated_time_min INT NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (search_id) REFERENCES ride_searches(search_id) ON DELETE CASCADE,
    FOREIGN KEY (provider_id) REFERENCES ride_providers(provider_id) ON DELETE CASCADE
);

-- 5. Favourite Routes (user-owned saved routes)
CREATE TABLE favourite_routes (
    favourite_id INT AUTO_INCREMENT PRIMARY KEY,
    user_id INT NOT NULL,
    source VARCHAR(255) NOT NULL,
    destination VARCHAR(255) NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    UNIQUE (user_id, source, destination),
    FOREIGN KEY (user_id) REFERENCES users(user_id) ON DELETE CASCADE
);
```

---

## 6. How to Set Up and Run

### Prerequisites
- **JDK 17+** (`java -version`)
- **Apache Maven 3.8+** (`mvn -v`)
- **MySQL Server 8.0+**

### Configuration (Environment Variables)
Copy `.env.example` or set your system environment variables:
```bash
# Windows PowerShell
$env:DB_URL="jdbc:mysql://localhost:3306/rideradar_db?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC"
$env:DB_USER="root"
$env:DB_PASSWORD="your_mysql_password"
$env:PORT="8081"
```

### Build & Run
```bash
# 1. Compile and run unit tests
mvn clean test

# 2. Start the RideRadar Application
mvn compile exec:java -Dexec.mainClass="com.rideradar.App"
```

### Accessing the Web Application
Open your browser and navigate to:  
👉 **`http://localhost:8081`**

---

## 7. Viva Voce Cheat Sheet for CE3 Evaluation

**Q1: Why did you not use Spring Boot?**  
*Answer:* As per our university course requirements, we implemented the core network communication using standard Java SE library `com.sun.net.httpserver.HttpServer` with multithreading via `ExecutorService`. This allows us to demonstrate low-level understanding of sockets, HTTP lifecycle, and Java concurrency without abstract third-party black-box frameworks.

**Q2: How do you prevent SQL Injection?**  
*Answer:* We exclusively use JDBC `PreparedStatement` with parameterized placeholders (`?`), preventing arbitrary malicious SQL query modification.

**Q3: Where is Polymorphism used in the project?**  
*Answer:* We defined the `FareCalculator` interface. The `FareService` handles calculation calls polymorphically through the interface without knowing the specific concrete class (`UberFareCalculator`, `OlaFareCalculator`, or `RapidoFareCalculator`), dynamically retrieved via `FareCalculatorFactory`.

**Q4: How does the application handle offline database scenarios?**  
*Answer:* `ProviderDAO` and `DBConnection` include graceful fallbacks with predefined standard rate cards, ensuring the application remains interactive even if MySQL connection is briefly interrupted.

## Project Structure and Verification

- `src/main/java/com/rideradar/model`: Java domain models and vehicle categories.
- `src/main/java/com/rideradar/dao`: JDBC persistence using prepared statements.
- `src/main/java/com/rideradar/service`: validation and application business logic.
- `src/main/java/com/rideradar/server`: embedded HTTP server and API handlers.
- `src/main/resources/schema.sql`: additive, non-destructive MySQL schema for a fresh setup; runtime alignment preserves existing rows.
- `src/main/resources/web`: responsive HTML, CSS and vanilla JavaScript frontend.
- `src/test/java/com/rideradar`: JUnit 4 unit and MySQL-backed integration tests.

Run the complete test suite from the repository root with `mvn test`. Tests that require MySQL are skipped only when `DB_USER` or `DB_PASSWORD` is not configured; with credentials present, connection or schema failures fail the tests. The application uses route estimates from OpenStreetMap/OSRM when available and its local corridor estimator as an offline fallback. Fare comparisons are estimates, not live provider quotes or bookings.
