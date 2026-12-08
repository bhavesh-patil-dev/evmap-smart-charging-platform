# EVMap – Smart EV Charging Station Locator & Live Tracking Platform

EVMap is a full-stack Java Spring Boot & MySQL web platform designed to help electric vehicle users across India discover charging stations on an interactive map, verify charger types and availability sources, compute driving routes, and reserve charging slots at participating stations.

---

## Key Features

- **Interactive Map Discovery (Leaflet + OpenStreetMap + MarkerCluster)**
  - Bounding-box & nearby Haversine loading, color-coded markers (`Available` Green, `Limited` Orange, `Occupied` Red, `Unavailable/Unknown` Grey, `Selected` Blue), rich marker popups, and synchronized station list/map views.
- **Location Tracking & Radius Search**
  - Browser Geolocation API ("Use My Location") with live tracking stop toggle, configurable radius (`5`, `10`, `25`, `50`, `100` km), and friendly fallback to city/area/PIN search if permission is denied.
- **Transparent Availability & Demo Mode**
  - Availability records track `status` (`AVAILABLE`, `OCCUPIED`, `UNAVAILABLE`, `MAINTENANCE`, `UNKNOWN`), `data_source` (`OWNER`, `ADMIN`, `EXTERNAL_PROVIDER`, `DEMO_SIMULATION`), `updated_by`, and `last_updated`.
  - Development demo stations and simulated availability updates are explicitly labelled as `DEMO` / `Demo / Simulated Status`. Physical charger hardware telemetry is never fabricated.
- **Open Charge Map Integration**
  - Backend Open Charge Map v3 client (`OCM_API_KEY` via environment variable), deduplicating on `(source_type, external_station_id)`, logging sync metrics to `station_sync_logs`, and falling back gracefully to stored DB stations when offline or unconfigured.
- **OSRM Route Visualization**
  - Driving routes rendered via OSRM (`router.project-osrm.org`) with Haversine distance fallback and external OpenStreetMap navigation link.
- **Charging Slot Reservation**
  - Transactional booking engine (`Isolation.SERIALIZABLE`) preventing overlapping slot double-booking on the same connector, enforcing future-only windows, station reservation eligibility, booking ownership cancellation rules, and a clearly labelled **Demo Payment** flow.
- **Role-Based Dashboards (Spring Security + BCrypt + CSRF)**
  - **Driver (`USER`)**: Favourites, slot bookings, cancellation, ratings/reviews, issue reporting, profile management.
  - **Station Owner (`OWNER`)**: Station submission (`PENDING` until admin approval), image uploads, connector & availability updates, booking management.
  - **Administrator (`ADMIN`)**: Platform KPIs, station approval/rejection queue, **Import EV Stations** by State/City + sync logs, user/owner status control, and complaint resolution.

---

## Technology Stack

- **Backend**: Java 17+ (verified on JDK 23.0.1), Spring Boot 3.4.2, Spring MVC, Spring Data JPA / Hibernate 6, Spring Security 6, Bean Validation, Maven Wrapper (`mvnw`)
- **Frontend**: Thymeleaf, HTML5, CSS3, Bootstrap 5.3, Bootstrap Icons, Leaflet.js 1.9.4, Leaflet.markercluster, Fetch API
- **Database**: MySQL 8.0+ / 9.x (normalized 16-table schema); H2 (MySQL compatibility mode) for automated tests

---

## Project Architecture

```text
com.evmap
├── config          # SecurityConfig, WebConfig, RoleAndDemoSeeder, DemoStationSeeder
├── controller
│   ├── api         # REST API controllers (/api/**)
│   └── web         # Thymeleaf MVC page controllers
├── dto             # Request/Response DTOs (auth, station, booking, sync, admin, etc.)
├── entity          # 16 JPA entities + status enums
├── exception       # GlobalExceptionHandler & custom exceptions
├── integration
│   ├── openchargemap
│   └── routing
├── mapper          # StationMapper (honest availability & summary aggregation)
├── repository      # Spring Data JPA repositories
├── scheduler       # StationSyncScheduler, DemoAvailabilitySimulator
├── security        # CustomUserDetails, CustomUserDetailsService, SecurityUtils
├── service         # Service interfaces + service.impl implementations
└── util            # GeoUtils (Haversine distance & bounding boxes)
```

---

## Database & Environment Setup

### 1. Create MySQL Schema
Run the SQL scripts in MySQL Workbench or the MySQL CLI:

```sql
SOURCE database/01_create_database.sql;
SOURCE database/02_schema.sql;
SOURCE database/03_sample_data.sql;
```

### 2. Configure Environment Variables
Copy `.env.example` or set these environment variables in your shell / IDE run configuration (never commit real passwords or keys):

| Variable | Description | Example |
|---|---|---|
| `DB_URL` | MySQL JDBC URL | `jdbc:mysql://localhost:3306/evmap_db?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=Asia/Kolkata` |
| `DB_USERNAME` | MySQL username | `your_mysql_user` |
| `DB_PASSWORD` | MySQL password | `your_mysql_password` |
| `OCM_API_KEY` | Optional Open Charge Map v3 API key | *(obtain free at openchargemap.org)* |
| `EVMAP_SEED_DEMO_DATA` | Seed demo accounts & Maharashtra demo stations | `true` |
| `EVMAP_DEMO_SIMULATION_ENABLED` | Enable clearly labelled demo availability simulation | `true` |
| `APP_UPLOAD_DIR` | Local folder for station photo uploads | `uploads/stations` |

### 3. Obtaining an Open Charge Map API Key (Optional)
1. Register or sign in at [openchargemap.org](https://openchargemap.org/site/develop/api).
2. Generate an API key under **My Profile -> My Apps**.
3. Set `OCM_API_KEY=<your-key>` before starting EVMap.
4. Sign in as Admin and open **Admin Dashboard -> Import EV Stations** to import stations by State and City.

---

## Build, Test & Run

### Run Automated Tests (H2 in-memory MySQL mode)
```powershell
.\mvnw.cmd test
```

### Run the Application (against MySQL)
```powershell
$env:DB_URL="jdbc:mysql://localhost:3306/evmap_db?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=Asia/Kolkata"
$env:DB_USERNAME="your_user"
$env:DB_PASSWORD="your_password"
.\mvnw.cmd spring-boot:run
```

Then open: `http://localhost:8080`

---

## Demo Accounts (Development Only)

When `EVMAP_SEED_DEMO_DATA=true` and the `users` table is empty on first startup, EVMap seeds three development demo accounts (override passwords via `EVMAP_DEMO_ADMIN_PASSWORD`, `EVMAP_DEMO_OWNER_PASSWORD`, `EVMAP_DEMO_USER_PASSWORD`):

| Role | Email | Default Dev Password |
|---|---|---|
| Admin | `admin@evmap.demo` | `DemoAdmin@123` |
| Station Owner | `owner@evmap.demo` | `DemoOwner@123` |
| EV Driver (User) | `user@evmap.demo` | `DemoUser@123` |

Demo stations are seeded across **Pune, Mumbai, Nashik, Nagpur, Jalgaon, and Chhatrapati Sambhajinagar**, all explicitly tagged `[DEMO]`.

---

## REST API Overview

- **Auth**: `POST /api/auth/register`, `POST /api/auth/login`, `POST /api/auth/logout`, `GET /api/auth/me`, `PUT /api/auth/profile`, `PUT /api/auth/password`
- **Public Stations & Map**: `GET /api/stations`, `GET /api/stations/{id}`, `GET /api/stations/nearby`, `GET /api/stations/bbox`, `GET /api/stations/search`, `GET /api/stations/{id}/connectors`, `GET /api/stations/{id}/availability`
- **Availability & SSE**: `GET /api/connectors/{id}/availability`, `PUT /api/connectors/{id}/availability` (Owner/Admin), `GET /api/availability/stream`
- **Routing**: `GET /api/routing/route`
- **Bookings**: `POST /api/bookings`, `GET /api/bookings/my`, `GET /api/bookings/{id}`, `PUT /api/bookings/{id}/cancel`, `GET /api/bookings/connector/{connectorId}/slots`
- **Community**: `POST/DELETE /api/favourites/{stationId}`, `GET /api/favourites`, `GET/POST /api/stations/{id}/reviews`, `POST /api/complaints`, `GET /api/complaints/my`
- **Owner**: `GET/POST /api/owner/stations`, `PUT /api/owner/stations/{id}`, `POST /api/owner/stations/{id}/connectors`, `POST /api/owner/stations/{id}/images`, `GET /api/owner/bookings`, `PUT /api/owner/bookings/{id}/complete`
- **Admin**: `GET /api/admin/dashboard`, `GET /api/admin/stations/pending`, `PUT /api/admin/stations/{id}/approve`, `PUT /api/admin/stations/{id}/reject`, `GET/PUT /api/admin/users`, `GET /api/admin/bookings`, `GET/PUT /api/admin/complaints`, `POST /api/admin/sync-stations`, `GET /api/admin/sync-logs`
