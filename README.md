# EventPass — Event Ticket Booking System

A full-stack Event Ticket Booking System built using strict **Red -> Green -> Refactor** Test-Driven Development (TDD), **Java 21 + Spring Boot 3** on the backend, **PostgreSQL** for persistence, and **React + TypeScript + Tailwind CSS** on the frontend.

## Overview & Features

- **Stateless Authentication & RBAC**: BCrypt password hashing, HMAC-SHA256 JWT tokens (`jjwt`), `USER` registration, startup-seeded `ADMIN` account, and Spring Security method-level role checks (`ROLE_ADMIN`).
- **Event Catalog & Dynamic Search**: Upcoming event listing and multi-criteria filtering (name, venue, category, date range, price range) powered by JPA Specifications.
- **Transactional Ticket Booking & Cancellation**:
  - Enforces unique event codes on creation and update.
  - Enforces whole-number ticket counts (`1` to `5`, and `<= seatsAvailable`) and `add-seats` counts (`1` to `5`).
  - Blocks bookings for past or already-started events using an injectable `java.time.Clock` bean.
  - Uses pessimistic row locking (`PESSIMISTIC_WRITE`) inside `@Transactional` methods to prevent overselling.
  - Captures `totalPrice` (`unitPrice × tickets`) at booking time.
  - Allows only the booking's owner to cancel before the event starts, restoring seats atomically and preventing double cancellation.
- **Consistent API Error Handling**: Global `@RestControllerAdvice` returning structured JSON error bodies (`400`, `401`, `403`, `404`, `409`).
- **Responsive SPA**: Login/Register, Dashboard grid, Search & Filter bar, Booking modal with live total, My Bookings with conditional Cancel buttons, and an Admin Event Management panel.

## Repository Layout

```text
├── backend/            # Java 21 / Spring Boot 3 Maven API
├── frontend/           # React + Vite + TypeScript + Tailwind SPA
├── prompts/            # AI session export directory
├── screenshots/        # Application UI screenshots
├── docker-compose.yml  # Local PostgreSQL 16 database
└── README.md
```

## API Endpoints (`/api`)

| Group | Method & Path | Access | Description |
| :--- | :--- | :--- | :--- |
| Auth | `POST /api/auth/register` | Public | Register a new `USER` account and return JWT |
| Auth | `POST /api/auth/login` | Public | Authenticate user or admin and return JWT |
| Events | `GET /api/events` | Authenticated | List all upcoming events ordered by date |
| Events | `GET /api/events/search` | Authenticated | Filter by `name`, `venue`, `category`, `dateFrom`, `dateTo`, `minPrice`, `maxPrice` |
| Events | `POST /api/events` | `ADMIN` | Create event (rejects duplicate `code` with `409`) |
| Events | `PUT /api/events/{id}` | `ADMIN` | Update event (rejects duplicate `code` with `409`) |
| Events | `DELETE /api/events/{id}` | `ADMIN` | Delete event (`409` if bookings exist) |
| Events | `POST /api/events/{id}/add-seats` | `ADMIN` | Add whole number `1 <= seats <= 5` |
| Bookings | `POST /api/events/{id}/book` | Authenticated | Book `1 <= tickets <= 5` atomically (`201`) |
| Bookings | `GET /api/bookings/me` | Authenticated | List logged-in user's bookings |
| Bookings | `POST /api/bookings/{id}/cancel` | Owner | Cancel booking before event starts and restore seats |

## Setup & Run Locally

### Prerequisites
- **Java**: OpenJDK 21 (`21.0.13.1` verified)
- **Maven**: 3.9+ (`3.10.0` verified)
- **Node.js & npm**: Node 20+ / npm 10+ (`Node v26.13.1` / `npm 12.2.3` verified)
- **Docker & Docker Compose**: for running PostgreSQL locally

### 1. Start PostgreSQL
```bash
docker compose up -d
```

### 2. Environment Configuration (optional overrides)
Backend defaults in `backend/src/main/resources/application.yml` match `docker-compose.yml` out of the box:

| Variable | Default | Description |
| :--- | :--- | :--- |
| `DB_URL` | `jdbc:postgresql://localhost:5432/event_booking` | PostgreSQL JDBC URL |
| `DB_USERNAME` | `eventbooking` | Database username |
| `DB_PASSWORD` | `eventbooking` | Database password |
| `JWT_SECRET` | Base64 256-bit dev secret | Signing key for JWTs |
| `JWT_EXPIRATION_MS` | `86400000` | JWT lifetime in ms |
| `ADMIN_NAME` | `System Admin` | Seeded admin display name |
| `ADMIN_EMAIL` | `admin@eventbooking.com` | Seeded admin login email |
| `ADMIN_PASSWORD` | `Admin@123` | Seeded admin password |
| `CORS_ALLOWED_ORIGINS` | `http://localhost:5173,http://127.0.0.1:5173` | Allowed frontend origins |

### 3. Start the Backend
```bash
cd backend
mvn spring-boot:run
```
*(To run without Docker using H2 in PostgreSQL compatibility mode, use `mvn spring-boot:test-run -Dspring-boot.run.profiles=test`.)*

### 4. Start the Frontend
```bash
cd frontend
npm install
npm run dev
```
Open `http://localhost:5173` in your browser. Vite proxies `/api` requests to `http://localhost:8080`.

### 5. Run All Tests & Coverage
```bash
# Backend unit + integration tests (H2 in PostgreSQL mode) & JaCoCo report
cd backend
mvn test
mvn verify

# Frontend Vitest + React Testing Library suite & production build
cd ../frontend
npm test
npm run build
```

## Screenshots

### Login
![Login Page](screenshots/login.png)

### Dashboard (Upcoming Events)
![Dashboard](screenshots/dashboard.png)

### Search & Filter
![Search and Filter](screenshots/search.png)

### Ticket Booking Modal
![Ticket Booking](screenshots/booking.png)

### My Bookings
![My Bookings](screenshots/my-bookings.png)

### Admin Panel
![Admin Event Management](screenshots/admin.png)

## Test Report

### Backend (`mvn verify` — JUnit 5, Mockito, MockMvc, Spring Boot Test)
All **48 backend tests** passed (`0` failures, `0` errors, `0` skipped):

| Test Suite | Type | Tests | Failures | Errors | Time |
| :--- | :--- | ---: | ---: | ---: | ---: |
| `EventBookingApplicationTests` | Context / Clock Bean | 1 | 0 | 0 | 1.656s |
| `JwtServiceTest` | Unit (`Clock` fixed) | 2 | 0 | 0 | 0.018s |
| `AuthServiceTest` | Unit (Mockito) | 5 | 0 | 0 | 0.380s |
| `EventServiceTest` | Unit (Mockito) | 11 | 0 | 0 | 0.068s |
| `BookingServiceTest` | Unit (Mockito) | 12 | 0 | 0 | 1.742s |
| `AuthControllerIntegrationTest` | Integration (MockMvc) | 5 | 0 | 0 | 0.551s |
| `EventControllerIntegrationTest` | Integration (MockMvc) | 7 | 0 | 0 | 1.912s |
| `BookingControllerIntegrationTest` | Integration (MockMvc) | 5 | 0 | 0 | 24.556s |
| **Total** | | **48** | **0** | **0** | |

### JaCoCo Code Coverage (`backend/target/site/jacoco/index.html`)

| Package | Instructions | Branches | Lines |
| :--- | ---: | ---: | ---: |
| `com.eventbooking.controller` | 107 / 107 (100.0%) | — (100.0%) | 24 / 24 (100.0%) |
| `com.eventbooking.exception` | 120 / 125 (96.0%) | 6 / 6 (100.0%) | 34 / 35 (97.1%) |
| `com.eventbooking.repository` | 130 / 130 (100.0%) | 17 / 18 (94.4%) | 20 / 20 (100.0%) |
| `com.eventbooking.service` | 577 / 583 (99.0%) | 32 / 36 (88.9%) | 129 / 129 (100.0%) |
| `com.eventbooking.dto` | 310 / 322 (96.3%) | 9 / 12 (75.0%) | 54 / 58 (93.1%) |
| `com.eventbooking.security` | 386 / 426 (90.6%) | 13 / 22 (59.1%) | 114 / 126 (90.5%) |
| `com.eventbooking.config` | 53 / 53 (100.0%) | 1 / 2 (50.0%) | 18 / 18 (100.0%) |
| `com.eventbooking.entity` | 292 / 337 (86.6%) | 5 / 9 (55.6%) | 88 / 109 (80.7%) |
| `com.eventbooking` | 3 / 8 (37.5%) | — (100.0%) | 1 / 3 (33.3%) |
| **Total** | **1978 / 2091 (94.6%)** | **83 / 105 (79.0%)** | **482 / 522 (92.3%)** |

### Frontend (`npm test` & `npm run build` — Vitest + React Testing Library)
All **5 test files (11 tests)** passed, and TypeScript (`tsc -b`) + Vite production build succeeded:
- `src/test/EventCard.test.tsx`: 3 passed (enabled Book state, Sold Out disabled state, Already Started disabled state)
- `src/test/BookModal.test.tsx`: 3 passed (max 5 cap, available seats cap when < 5, booking 5 tickets)
- `src/test/MyBookingsPage.test.tsx`: 1 passed (Cancel button visibility restricted to upcoming confirmed bookings, cancellation flow)
- `src/test/DashboardAndAuth.test.tsx`: 3 passed (unauthenticated redirect, role-based Admin nav visibility, search + booking flow)
- `src/test/AdminPage.test.tsx`: 1 passed (admin event listing, max 5 seat addition validation, event creation)

## My AI Usage

- **AI Tools Used**: I used **Antigravity** (powered by **Gemini**), along with its built-in browser subagent for live end-to-end UI verification and screenshot capture.
- **How AI Was Used**:
  1. **Project Scaffolding & Architecture**: Designed the layered Spring Boot 3 architecture (`controller -> service -> repository`), Java record DTOs, `Clock`-injected time validation, and `@RestControllerAdvice` error model.
  2. **Strict Red -> Green -> Refactor TDD**: Guided every backend feature sequentially (`auth -> events CRUD -> search -> add-seats -> booking -> bookings/me -> cancellation -> delete-event guard`) by writing failing unit (Mockito) and integration (MockMvc) tests first, verifying failures with `mvn test`, implementing the minimal passing code, and refactoring shared helpers into separate commits.
  3. **Frontend Implementation & Testing**: Built the React + TypeScript + Tailwind SPA components, route guards, API client, and Vitest + React Testing Library suite.
  4. **Live Verification & Debugging**: Ran the backend and Vite dev server locally, seeded events, and drove the live browser across Login, Dashboard, Search, Booking, My Bookings, and Admin views.
- **Reflection on Workflow Impact**:
  - Using AI accelerated boilerplate creation (Spring Security JWT filter chain, JPA Specifications, Tailwind layouts) while keeping discipline through explicit Red-Green-Refactor checkpoints.
  - Automated end-to-end verification caught two subtle real-world bugs that unit tests alone missed: (1) Node 26's experimental global `localStorage` shadowing jsdom in Vitest unless polyfilled in `setup.ts`, and (2) `application-test.yml` missing `http://127.0.0.1:5173` in `allowed-origins`, which caused CORS `403` responses when visiting the Vite dev server by IP instead of `localhost`. Fixing both issues made the test harness and local dev experience solid.
