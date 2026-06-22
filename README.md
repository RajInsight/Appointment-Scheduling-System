# Appointment Scheduling System

A production-grade healthcare appointment scheduling REST API built with **Java 21** and **Spring Boot 3.5**. It demonstrates JWT authentication with refresh tokens, role- and resource-based authorization, a slot-centric booking engine with business-rule validation, Redis caching, soft delete + auditing, pagination/search via JPA Specifications, idempotent booking, scheduled email reminders, OpenAPI docs, and a Testcontainers-backed test suite with a JaCoCo coverage gate.

---

## Table of Contents

- [Tech Stack](#tech-stack)
- [Features](#features)
- [Architecture](#architecture)
- [Data Model](#data-model)
- [Booking Flow](#booking-flow)
- [Quick Start (Docker Compose)](#quick-start-docker-compose)
- [Local Development](#local-development)
- [Configuration](#configuration)
- [Seeded Accounts](#seeded-accounts)
- [API Reference](#api-reference)
- [Business Rules](#business-rules)
- [Testing & Coverage](#testing--coverage)
- [Project Structure](#project-structure)
- [Environment Notes](#environment-notes)

---

## Tech Stack

| Concern          | Technology                                   |
| ---------------- | -------------------------------------------- |
| Language         | Java 21                                       |
| Framework        | Spring Boot 3.5 (Web, Data JPA, Security, Validation, Cache, Mail, Actuator) |
| Database         | PostgreSQL 17 + Hibernate ORM                |
| Migrations       | Flyway                                        |
| Cache            | Redis                                         |
| Auth             | Spring Security + JWT (jjwt)                  |
| Mapping          | MapStruct                                     |
| Boilerplate      | Lombok                                        |
| API Docs         | springdoc-openapi (Swagger UI)               |
| Testing          | JUnit 5, Mockito, Testcontainers, JaCoCo     |
| Build / Deploy   | Maven, Docker, Docker Compose                |

## Features

- **Authentication**: register, login, refresh (rotating, persisted refresh tokens), logout; roles `ADMIN`, `DOCTOR`, `PATIENT`.
- **Authorization**: method-level `@PreAuthorize` (role) plus resource-based checks (a patient/doctor can only touch their own resources).
- **Doctors**: CRUD, search/filter (specialization, experience, name, active), availability, leave, consultation-fee updates, statistics.
- **Slots**: generate 16 × 30-minute slots (09:00–17:00) per day; capacity via `booked_count` vs `max_bookings`.
- **Appointments**: slot-centric booking with full validation, follow-up discounts, cancellation window, reschedule, complete, no-show.
- **Medical Records**: created only for completed appointments; one record per appointment.
- **Cross-cutting**: pagination/sorting on all list endpoints, JPA Specification search, soft delete, audit fields (`createdAt/updatedAt/createdBy/updatedBy`), idempotent booking via `Idempotency-Key`, consistent `ApiResponse`/`ErrorResponse` envelopes, global exception handling with correct HTTP status codes, optimistic locking, and N+1 avoidance via `@EntityGraph`/fetch joins/`@BatchSize`.
- **Notifications**: scheduled (every 30 min) email reminders for appointments in the next 24 hours, sent via SMTP (Mailpit in dev).

## Architecture

Layered architecture with a strict `Controller → Service → Repository` flow. DTOs (Java records) cross the API boundary; entities never leave the persistence layer.

```mermaid
flowchart LR
  client[Client] -->|JWT| controller[Controllers]
  controller --> service[Services]
  service --> repo[Repositories]
  repo --> db[(PostgreSQL)]
  service --> cache[(Redis)]
  service --> mail[SMTP / Mailpit]
  scheduler[Reminder Scheduler] --> service
```

## Data Model

```mermaid
erDiagram
  USER ||--o| DOCTOR : links
  USER ||--o| PATIENT : links
  USER ||--o{ REFRESH_TOKEN : has
  DOCTOR ||--o{ DOCTOR_AVAILABLE_DAY : has
  DOCTOR ||--o{ DOCTOR_LEAVE : has
  DOCTOR ||--o{ TIME_SLOT : offers
  DOCTOR ||--o{ APPOINTMENT : handles
  PATIENT ||--o{ APPOINTMENT : books
  PATIENT ||--o{ MEDICAL_RECORD : owns
  TIME_SLOT ||--o{ APPOINTMENT : fills
  APPOINTMENT ||--o| MEDICAL_RECORD : yields
```

## Booking Flow

```mermaid
sequenceDiagram
  participant P as Patient
  participant API as AppointmentController
  participant IDEM as IdempotencyService
  participant SVC as AppointmentService
  participant DB as PostgreSQL

  P->>API: POST /api/appointments (Idempotency-Key)
  API->>IDEM: execute(key, userId, body)
  alt key already seen (same body)
    IDEM-->>API: stored response (replay)
  else new request
    IDEM->>SVC: book()
    SVC->>SVC: validate patient, doctor, slot, date,<br/>availability, leave, capacity, duplicates
    SVC->>SVC: compute follow-up discount
    SVC->>DB: save appointment + increment slot
    SVC-->>IDEM: AppointmentResponse
    IDEM->>DB: store idempotent response
  end
  API-->>P: 201 Created
```

## Quick Start (Docker Compose)

The fastest way to run everything (app + PostgreSQL + Redis + Mailpit):

```bash
docker compose up --build
```

Then open:

- Swagger UI: <http://localhost:8080/swagger-ui.html>
- Mailpit (captured reminder emails): <http://localhost:8025>
- Health: <http://localhost:8080/actuator/health>

Stop and remove volumes:

```bash
docker compose down -v
```

## Local Development

**Prerequisites**: JDK 21 (recommended) or 25, Maven 3.9+, Docker (for PostgreSQL/Redis and Testcontainers).

1. Start backing services:

   ```bash
   docker run -d --name pg  -e POSTGRES_DB=healthcare -e POSTGRES_USER=postgres -e POSTGRES_PASSWORD=postgres -p 5432:5432 postgres:17-alpine
   docker run -d --name redis -p 6379:6379 redis:8-alpine
   docker run -d --name mailpit -p 1025:1025 -p 8025:8025 axllent/mailpit:latest
   ```

2. Run the app:

   ```bash
   mvn spring-boot:run
   ```

   On **JDK 25**, ByteBuddy must tolerate the newer class-file version. The Maven build already passes `-Dnet.bytebuddy.experimental=true`; when running the jar directly use:

   ```bash
   java -Dnet.bytebuddy.experimental=true -jar target/app.jar
   ```

## Configuration

All settings have sensible defaults and are overridable via environment variables (see `application.yml`).

| Variable           | Default                                          | Description                  |
| ------------------ | ------------------------------------------------ | ---------------------------- |
| `DB_URL`           | `jdbc:postgresql://localhost:5432/healthcare`    | JDBC URL                     |
| `DB_USERNAME`      | `postgres`                                        | DB user                      |
| `DB_PASSWORD`      | `postgres`                                        | DB password                  |
| `REDIS_HOST`       | `localhost`                                       | Redis host                   |
| `REDIS_PORT`       | `6379`                                            | Redis port                   |
| `MAIL_HOST`        | `localhost`                                       | SMTP host (Mailpit)          |
| `MAIL_PORT`        | `1025`                                            | SMTP port                    |
| `JWT_SECRET`       | (dev default, Base64)                             | HMAC signing secret (override in prod) |
| `JWT_ACCESS_EXP_MS`| `900000` (15 min)                                 | Access token TTL             |
| `JWT_REFRESH_EXP_MS`| `604800000` (7 days)                             | Refresh token TTL            |

## Seeded Accounts

Flyway seeds demo data (migration `V2`). Passwords are BCrypt-hashed.

| Username   | Password      | Role    | Linked            |
| ---------- | ------------- | ------- | ----------------- |
| `admin`    | `Admin@123`   | ADMIN   | —                 |
| `dr.house` | `Doctor@123`  | DOCTOR  | Doctor #1 (Diagnostics) |
| `dr.grey`  | `Doctor@123`  | DOCTOR  | Doctor #2 (Cardiology)  |
| `jdoe`     | `Patient@123` | PATIENT | Patient #1        |
| `jroe`     | `Patient@123` | PATIENT | Patient #2        |

Example login:

```bash
curl -s http://localhost:8080/api/auth/login \
  -H 'Content-Type: application/json' \
  -d '{"username":"admin","password":"Admin@123"}'
```

## API Reference

Interactive docs at `/swagger-ui.html`; raw spec at `/v3/api-docs`.

| Area            | Endpoints                                                                 |
| --------------- | ------------------------------------------------------------------------- |
| Auth            | `POST /api/auth/register`, `/login`, `/refresh`, `/staff` (admin), `/logout` |
| Doctors         | `POST/GET/PUT/DELETE /api/doctors`, `/search`, `/{id}/availability`, `/{id}/appointments`, `/{id}/statistics`, `/{id}/leave`, `/{id}/consultation-fee` |
| Patients        | `POST/GET/PUT/DELETE /api/patients`, `/{id}/appointments`, `/{id}/upcoming`, `/{id}/history` |
| Slots           | `POST /api/slots/generate`, `GET /api/slots/{doctorId}/{date}`            |
| Appointments    | `POST /api/appointments`, `GET /api/appointments`, `/{id}`, `PUT /{id}/cancel`, `/reschedule`, `/complete`, `/no-show` |
| Medical Records | `POST /api/medical-records`, `/patient/{id}`, `/doctor/{id}`, `/{id}`     |
| Statistics      | `GET /api/statistics/doctor/{id}`                                         |

All list endpoints accept `page`, `size`, and `sort` (e.g. `?page=0&size=20&sort=appointmentDate,desc`). Responses use a consistent envelope:

```json
{ "success": true, "message": "Appointment booked", "data": { }, "timestamp": "2026-06-22T12:00:00" }
```

Errors:

```json
{ "success": false, "status": 409, "error": "Conflict", "message": "Selected slot is fully booked", "path": "/api/appointments", "timestamp": "2026-06-22T12:00:00" }
```

A ready-to-use Postman collection is in [`postman/appointment-scheduling-system.postman_collection.json`](postman/appointment-scheduling-system.postman_collection.json). Run **Auth → Login** first; the access token is captured automatically.

## Business Rules

- Working hours **09:00–17:00**, **30-minute** slots → 16 slots/day.
- No past appointments; bookable at most **30 days** in advance.
- A patient cannot hold two active appointments with the same doctor on the same day.
- **Cancellation** allowed only until **4 hours** before the appointment.
- **Follow-up discount**: if the new appointment is within **7 days** of the patient's last *completed* visit with that doctor, a **20%** discount applies (`finalFee = fee − discount`).
- **Medical records** can be created only for a `COMPLETED` appointment (one per appointment).
- **Idempotency**: `POST /api/appointments` honors an `Idempotency-Key` header (scoped per user + request-body hash).

## Testing & Coverage

```bash
mvn verify
```

- **Unit tests** (Mockito) cover services, security, idempotency, and the exception handler.
- **Controller tests** (standalone MockMvc) cover the web layer.
- **Repository & integration tests** use **Testcontainers** (PostgreSQL) and run the full HTTP stack; they auto-skip when Docker is unavailable (`@Testcontainers(disabledWithoutDocker = true)`).
- **JaCoCo** enforces a **70%** line-coverage gate (`mvn verify` fails below it); current coverage is ~**85%** on the gated bundle.

## Project Structure

```text
src/main/java/com/healthcare
├── config         # Security, OpenAPI, Redis, Audit, Scheduler, properties
├── controller     # REST controllers
├── service        # Business logic
├── repository     # Spring Data JPA repositories
├── specification  # JPA Specifications (search/filter)
├── scheduler      # Reminder scheduler
├── mapper         # MapStruct mappers
├── security       # JWT filter, service, principal, handlers
├── exception      # Custom exceptions + global handler
├── dto/{request,response}
├── entity         # JPA entities + enums + BaseEntity
└── constants
src/main/resources/db/migration  # Flyway V1 (schema) + V2 (seed)
```

## Environment Notes

- **JDK 25**: This project targets Java 21 bytecode. If you build/run on JDK 25 (officially unsupported by Spring Boot 3.5 / Hibernate at time of writing), the `-Dnet.bytebuddy.experimental=true` flag is required and is already wired into the Maven build and the suggested run command. The Docker image uses Temurin 21 for a clean runtime.
- **Docker Engine 29 + Testcontainers**: very new Docker daemons may be unreachable by the bundled `docker-java` client on Windows named pipes, which causes Testcontainers tests to skip. They run normally on standard Docker/CI environments.
```
