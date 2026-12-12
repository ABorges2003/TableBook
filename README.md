# 🍽️ TableBook

![Status](https://img.shields.io/badge/status-in%20progress-yellow?style=for-the-badge)
![Java](https://img.shields.io/badge/Java-21-ED8B00?style=for-the-badge&logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring_Boot-6DB33F?style=for-the-badge&logo=springboot&logoColor=white)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL-4169E1?style=for-the-badge&logo=postgresql&logoColor=white)
![Docker](https://img.shields.io/badge/Docker-2496ED?style=for-the-badge&logo=docker&logoColor=white)

> 🚧 Work in progress: built in phases, see the [roadmap](#️-roadmap).

TableBook is a REST API for restaurant reservations, built with Java and Spring Boot. Customers check free time slots and book a table. Staff manage tables, the daily reservation list and blocked dates. Managers see occupancy and no-show stats.

I come from C#/.NET (Blazor, ASP.NET Core) and I'm building this project to learn backend development in Java the right way. It also solves a real problem: a table must never be booked twice for the same time, even when two requests arrive at the same moment.

👉 **Want to try it?** The [user guide](docs/USER_GUIDE.md) walks you from a fresh clone to sending requests in Swagger UI, step by step.

## 🎯 Goals

- Learn Java and Spring Boot fundamentals by building a complete API.
- Model a real domain with clear business rules.
- Guarantee data consistency in the database, not only in code.
- Test properly: unit tests, integration tests against a real PostgreSQL, and a concurrency test.
- Ship it like a real project: Docker, CI, API docs.

## 📋 Features

| Feature | Description |
|---|---|
| Availability search | Free time slots for a restaurant, date and party size |
| Reservations | Create, change, cancel and list your own reservations |
| Smart table choice | Picks the smallest table that fits the party |
| No double booking | PostgreSQL exclusion constraint blocks overlapping reservations |
| Reservation lifecycle | Strict state transitions (pending, confirmed, seated, completed, cancelled, no-show) |
| Table management | Staff create and update tables by zone (indoor, terrace) |
| Blocked periods | Close the restaurant or block tables for holidays or private events |
| Manager stats | Occupancy rate, peak hours, no-show rate, average party size |
| Authentication | JWT-based, stateless, with roles (customer, staff, manager) |
| Email notifications | Confirmation email and a reminder 24h before |
| API docs | Swagger UI generated with springdoc-openapi |

## 🛠️ Tech stack

| Purpose | Technology |
|---|---|
| Language | Java 21 (LTS) |
| Framework | Spring Boot (Spring Web, Bean Validation) |
| Build | Maven (Maven Wrapper) |
| Persistence | Spring Data JPA (Hibernate) |
| Database | PostgreSQL |
| Migrations | Flyway |
| Security | Spring Security + JWT |
| API docs | springdoc-openapi (Swagger UI) |
| Email and jobs | Spring Mail + `@Scheduled` |
| Testing | JUnit 5, Mockito, Testcontainers |
| Containers | Docker + Docker Compose |
| CI | GitHub Actions |

## 🏗️ Project structure

Planned structure (packages by feature):

```
tablebook/
├── src/main/java/com/aborges/tablebook/
│   ├── auth/            → register, login, JWT, security config
│   ├── user/            → users and roles
│   ├── restaurant/      → restaurants, opening hours, blocked periods
│   ├── table/           → restaurant tables
│   ├── reservation/     → reservations, availability, lifecycle
│   ├── stats/           → manager statistics
│   ├── notification/    → confirmation and reminder emails
│   └── common/          → global error handling, shared config and utils
├── src/main/resources/
│   ├── db/migration/    → Flyway migrations (V1__..., V2__...)
│   └── application.yml  → config with dev and test profiles
├── src/test/java/       → unit and integration tests
├── .github/workflows/   → GitHub Actions CI
├── docker-compose.yml   → local PostgreSQL
├── .env.example         → example environment variables (fake values)
└── pom.xml              → Maven build
```

Each feature package has its own `controller`, `service`, `repository`, `dto` and `entity`.

## 🗃️ Data model

| Table | Main fields |
|---|---|
| `users` | id, name, email, password_hash, role, created_at |
| `restaurants` | id, name, address, timezone, meal_duration_minutes |
| `opening_hours` | id, restaurant_id, day_of_week, open_time, close_time |
| `restaurant_tables` | id, restaurant_id, number, capacity, zone |
| `reservations` | id, user_id, restaurant_id, table_id, start_time, end_time, party_size, status, notes, created_at |
| `blocked_periods` | id, restaurant_id, table_id (nullable), start_time, end_time, reason |

```mermaid
erDiagram
    USERS ||--o{ RESERVATIONS : makes
    RESTAURANTS ||--o{ OPENING_HOURS : has
    RESTAURANTS ||--o{ RESTAURANT_TABLES : has
    RESTAURANTS ||--o{ RESERVATIONS : receives
    RESTAURANTS ||--o{ BLOCKED_PERIODS : has
    RESTAURANT_TABLES ||--o{ RESERVATIONS : booked_for
    RESTAURANT_TABLES |o--o{ BLOCKED_PERIODS : blocks

    USERS {
        uuid id PK
        varchar name
        varchar email UK
        varchar password_hash
        varchar role
        timestamptz created_at
    }
    RESTAURANTS {
        uuid id PK
        varchar name
        varchar address
        varchar timezone
        int meal_duration_minutes
    }
    OPENING_HOURS {
        uuid id PK
        uuid restaurant_id FK
        smallint day_of_week
        time open_time
        time close_time
    }
    RESTAURANT_TABLES {
        uuid id PK
        uuid restaurant_id FK
        int number
        int capacity
        varchar zone
    }
    RESERVATIONS {
        uuid id PK
        uuid user_id FK
        uuid restaurant_id FK
        uuid table_id FK
        timestamptz start_time
        timestamptz end_time
        int party_size
        varchar status
        text notes
        timestamptz created_at
    }
    BLOCKED_PERIODS {
        uuid id PK
        uuid restaurant_id FK
        uuid table_id FK
        timestamptz start_time
        timestamptz end_time
        varchar reason
    }
```

Important rules:

- `end_time = start_time + meal_duration_minutes` of the restaurant.
- Two reservations overlap when `existing.start < requested.end AND existing.end > requested.start`.
- Only active reservations count for overlap: `PENDING`, `CONFIRMED`, `SEATED`.
- No overlap on the same table is enforced by a PostgreSQL **exclusion constraint** (`btree_gist`, `tstzrange(start_time, end_time)`), filtered to active statuses. The code checks first for a friendly message; the database is the final guarantee.
- Table numbers are unique within a restaurant (`UNIQUE (restaurant_id, number)`); a duplicate returns `409 Conflict`.
- A blocked period with `table_id = NULL` closes the whole restaurant.
- All timestamps are stored in UTC (`timestamptz`). Each restaurant has a timezone (`Europe/Lisbon` by default).

## 🔄 Reservation lifecycle

```mermaid
stateDiagram-v2
    [*] --> PENDING
    PENDING --> CONFIRMED
    PENDING --> CANCELLED
    CONFIRMED --> SEATED
    CONFIRMED --> CANCELLED
    CONFIRMED --> NO_SHOW
    SEATED --> COMPLETED
    COMPLETED --> [*]
    CANCELLED --> [*]
    NO_SHOW --> [*]
```

Any transition not shown here is rejected.

## 🔌 API endpoints

> The Role column is the planned access. Authentication and roles arrive in Phase 3; until then every implemented endpoint is open. Swagger UI shows what is implemented today.

### Auth

| Method | Endpoint | Role | Description |
|---|---|---|---|
| POST | `/auth/register` | Public | Create a customer account |
| POST | `/auth/login` | Public | Log in and get a JWT |

### Restaurants

| Method | Endpoint | Role | Description |
|---|---|---|---|
| GET | `/restaurants?page=&size=&sort=` | Public | List restaurants (paginated, sorted by name) |
| GET | `/restaurants/{id}` | Public | Get a restaurant |
| POST | `/restaurants` | Staff | Create a restaurant |
| PUT | `/restaurants/{id}` | Staff | Update a restaurant |

### Customers

| Method | Endpoint | Role | Description |
|---|---|---|---|
| GET | `/restaurants/{restaurantId}/availability?date=&partySize=` | Customer | Free time slots for a date and party size |
| POST | `/reservations` | Customer | Create a reservation |
| GET | `/reservations/me?status=&page=&size=` | Customer | My reservations (paginated, filter by status) |
| PATCH | `/reservations/{id}` | Customer | Change time or party size |
| DELETE | `/reservations/{id}` | Customer | Cancel (only up to X hours before) |

### Staff

| Method | Endpoint | Role | Description |
|---|---|---|---|
| GET | `/restaurants/{restaurantId}/reservations?date=&status=` | Staff | Reservations of the day |
| PATCH | `/reservations/{id}/status` | Staff | Set `SEATED`, `COMPLETED` or `NO_SHOW` |
| POST | `/restaurants/{restaurantId}/tables` | Staff | Add a table |
| GET | `/restaurants/{restaurantId}/tables?page=&size=&sort=` | Staff | List a restaurant's tables (sorted by number) |
| GET | `/tables/{id}` | Staff | Get a table |
| PUT | `/tables/{id}` | Staff | Update a table |
| POST | `/restaurants/{restaurantId}/blocked-periods` | Staff | Block dates or tables |

### Manager

| Method | Endpoint | Role | Description |
|---|---|---|---|
| GET | `/restaurants/{restaurantId}/stats?from=&to=` | Manager | Occupancy, peak hours, no-show rate, average party size |

## 🗺️ Roadmap

- [x] Phase 0: Project setup (Spring Boot, Maven, Docker Compose with PostgreSQL, Flyway)
- [x] Phase 1: Restaurants and tables (CRUD, DTOs, validation, global error handler)
- [ ] **Phase 2: Reservations and availability (overlap logic, exclusion constraint, concurrency test) → MVP**
- [ ] Phase 3: Authentication and authorization (Spring Security + JWT, roles)
- [ ] Phase 4: Reservation states, cancellation and blocked periods
- [ ] Phase 5: Manager statistics
- [ ] Phase 6: Confirmation emails and 24h reminders (`@Scheduled`)
- [ ] Phase 7: CI with GitHub Actions, complete Swagger docs, final README
- [ ] Extras: waiting list, joining tables for large groups

## 📖 How to run

Prerequisites:

- Java 21
- Docker and Docker Compose

Steps:

```bash
# 1. Create your local env file
cp .env.example .env

# 2. Start PostgreSQL
docker compose up -d

# 3. Run the API
./mvnw spring-boot:run
```

Flyway runs the migrations on startup.

Swagger UI: http://localhost:8080/swagger-ui.html

For a step-by-step walkthrough with example requests, see the [user guide](docs/USER_GUIDE.md).

## 🧪 Tests

```bash
./mvnw test
```

- Unit tests use JUnit 5 and Mockito.
- Integration tests use Testcontainers to start a real PostgreSQL. **Docker must be running.**
- H2 is not used: the exclusion constraint only exists in PostgreSQL.
- A concurrency test sends several reservations for the same table and time at once and checks that only one succeeds.

## ⚙️ Configuration

The app reads secrets from environment variables. A `.env.example` file lists them with fake values. The real `.env` is never committed.

Today only the `DB_*` variables are needed, and they are the only ones in `.env.example`. The others are planned and are added to `.env.example` in the phase that starts using them.

| Variable | Description | Used from |
|---|---|---|
| `DB_URL` | JDBC URL, e.g. `jdbc:postgresql://localhost:5432/tablebook` | Phase 0 |
| `DB_USER` | Database user | Phase 0 |
| `DB_PASSWORD` | Database password | Phase 0 |
| `SPRING_PROFILES_ACTIVE` | Active profile (`dev`, `test`). Optional: defaults to `dev` | Phase 0 |
| `JWT_SECRET` | Secret key used to sign JWTs | Phase 3 |
| `JWT_EXPIRATION_MINUTES` | Token lifetime | Phase 3 |
| `CANCELLATION_MIN_HOURS` | Minimum hours before the reservation to allow customer cancellation | Phase 4 |
| `MAIL_HOST` | SMTP host | Phase 6 |
| `MAIL_PORT` | SMTP port | Phase 6 |
| `MAIL_USERNAME` | SMTP user | Phase 6 |
| `MAIL_PASSWORD` | SMTP password | Phase 6 |
| `MAIL_FROM` | Sender address for emails | Phase 6 |

## 📄 License

This project is licensed under the MIT License. See [LICENSE](LICENSE).