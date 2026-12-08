# EVMap – Project Quick Notes & Credentials Guide

> **Note:** Local database credentials (`DB_USERNAME`, `DB_PASSWORD`, `OCM_API_KEY`, `SERVER_PORT`) are stored in the gitignored `.env` file at the project root so secrets are never committed to version control.

---

## 1. Demo Login Accounts (Development Only)

Seeded automatically on first startup when `EVMAP_SEED_DEMO_DATA=true`:

| Role                 | Email              | Default Dev Password | Dashboard / Main Route             |
| -------------------- | ------------------ | -------------------- | ---------------------------------- |
| **Admin**            | `admin@evmap.demo` | `DemoAdmin@123`      | `/admin/dashboard`                 |
| **Station Owner**    | `owner@evmap.demo` | `DemoOwner@123`      | `/owner/dashboard`                 |
| **EV Driver (User)** | `user@evmap.demo`  | `DemoUser@123`       | `/map`, `/my-bookings`, `/profile` |

*(Override passwords anytime via `EVMAP_DEMO_ADMIN_PASSWORD`, `EVMAP_DEMO_OWNER_PASSWORD`, and `EVMAP_DEMO_USER_PASSWORD` in `.env`.)*

---

## 2. Database & Environment Configuration (`.env`)

- **Database Name**: `evmap_db` (MySQL 8.0+ / 9.x)
- **Schema Scripts**:
  - `database/01_create_database.sql`
  - `database/02_schema.sql`
  - `database/03_sample_data.sql`
- **Local `.env` keys**:
  - `DB_URL` (e.g., `jdbc:mysql://localhost:3306/evmap_db?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=Asia/Kolkata`)
  - `DB_USERNAME` / `DB_PASSWORD` (stored locally in `.env`, excluded from Git)
  - `SERVER_PORT` (`8091` configured for Eclipse runs)
  - `OCM_API_KEY` (optional free key from `https://openchargemap.org/site/develop/api`)

---

## 3. Running in Eclipse & Terminal

### Eclipse
1. Import as **Existing Maven Project** (`d:\My_Project\new project`).
2. Refresh project (`F5`) if files were updated externally.
3. Run `src/main/java/com/evmap/EvMapApplication.java` as **Java Application**.
4. Open `http://localhost:8091` (or the `SERVER_PORT` configured in `.env`).

### Terminal (Maven Wrapper)
- Run all automated tests (H2 MySQL mode): `.\mvnw.cmd test`
- Run the server: `.\mvnw.cmd spring-boot:run`

---

## 4. Important Application URLs

- **Home**: `/`
- **Interactive EV Map**: `/map`
- **Stations Directory**: `/stations`
- **Station Details**: `/stations/{id}`
- **Slot Booking**: `/booking/{stationId}`
- **My Bookings**: `/my-bookings`
- **User Profile & Favourites**: `/profile`
- **Owner Dashboard**: `/owner/dashboard`
- **Admin Dashboard**: `/admin/dashboard`
- **Health Check**: `/actuator/health`

---

## 5. End-to-End Walkthrough & Modals

1. **Public Discovery**:
   - Search by city, area, station name, or PIN code on `/` or `/map`.
   - Use **Use My Location** (`5–100 km` radius) and **Stop Tracking** on `/map`.
   - Filter by AC/DC, Fast/Normal speed, Connector type, Min Power, Max Price, Available only, Open now, or Bookable.
   - Click a marker -> view popup -> **View Details**, **Get Directions**, or **Book Slot**.
2. **Driver (`user@evmap.demo`)**:
   - Toggle **Add to Favourite** and submit **Ratings & Reviews** on `/stations/{id}`.
   - Click **Report Issue** (`#complaintModal`) to report incorrect station details.
   - Reserve a charging window on `/booking/{id}` (Demo Payment flow + double-booking overlap prevention) and cancel if needed on `/my-bookings`.
3. **Station Owner (`owner@evmap.demo`)**:
   - **Register New Station** (`#stationFormModal`): fill station info, drop/drag pin on the **Leaflet Map Pin Picker** (or click **Use My GPS**), add initial connector, and submit (`PENDING` until admin approval).
   - **Edit** (`#stationFormModal`): update existing station fields and map coordinates.
   - **Connectors & Photos** (`#manageConnectorsModal`): update live connector status/available units, use **Add New Connector**, and upload station images.
   - Manage and mark confirmed driver bookings as **Complete**.
4. **Admin (`admin@evmap.demo`)**:
   - **Pending Approvals**: approve or reject owner-submitted stations.
   - **Import EV Stations**: select State/City and run Open Charge Map sync (logs saved in **Synchronization History**).
   - **All Stations / Users & Owners / Bookings / Complaints**: activate/deactivate stations, suspend/activate users, review bookings, and resolve/dismiss complaints.
