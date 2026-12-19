# OpsPilot — Enterprise IT Service Management Platform

OpsPilot is a full-stack Enterprise IT Service Management (ITSM) platform built with **Java 21 LTS**, **Spring Boot 3.4**, **MySQL 8**, **Flyway**, and **React (Vite + Tailwind CSS)**. It enables employees to report IT incidents, support agents to triage and resolve tickets within SLA targets, and administrators to govern users, routing rules, escalations, analytics, and security audits.

---

## Problem Statement

Internal IT support teams frequently rely on ad-hoc emails, spreadsheets, or unstructured chat threads. This leads to lost requests, uneven agent workloads, missed SLA targets, zero visibility into bottlenecks, and weak access control over sensitive support notes.

## Solution

OpsPilot centralizes the entire incident lifecycle into a secure, role-based web platform with:
- Deterministic smart ticket assignment weighted by skill match, availability, and active workload.
- Configurable SLA policies with automated background monitoring, pause/resume support, and duplicate-safe multi-level escalations.
- Real-time in-app notifications over WebSocket STOMP alongside fault-isolated SMTP email alerts.
- Live analytics powered directly by MySQL aggregate queries and Recharts visualizations.

---

## Key Features

- **Role-Based Access Control (RBAC)**: Isolated workspaces for `ADMIN`, `AGENT`, and `EMPLOYEE`.
- **Secure Authentication**:
  - Short-lived JWT access tokens stored in React memory (never `localStorage`).
  - `HttpOnly` refresh token cookies with SHA-256 hashing, rotation, and token-family reuse detection.
  - CSRF protection (`XSRF-TOKEN` / `X-XSRF-TOKEN`) on cookie-authenticated auth endpoints (`/refresh`, `/logout`).
  - BCrypt (`strength = 12`) password hashing and server-side resource ownership checks.
- **Full Ticket Lifecycle**:
  - Concurrency-safe yearly ticket numbering (`OPS-2026-00001`).
  - Centralized state machine (`OPEN`, `ASSIGNED`, `IN_PROGRESS`, `PENDING`, `RESOLVED`, `CLOSED`, `REOPENED`, `CANCELLED`) with mandatory status history trail.
  - Public replies vs staff-only **Private Internal Notes** (never returned to employee APIs).
  - Secure multipart attachments (size/MIME/extension validation, UUID filenames, path-traversal protection, authorized streaming downloads).
- **Smart Assignment Engine**: Weighted scoring (`SkillMatch + AvailabilityScore - WorkloadPenalty`) with capacity limits and deterministic tie-breaking; unassigned fallback notifies admins.
- **SLA & Escalation Engine**: Configurable UTC SLA targets (`CRITICAL` 5m/60m, `HIGH` 15m/240m, `MEDIUM` 60m/480m, `LOW` 240m/1440m), `scheduler_locks` multi-instance safe Spring Scheduler, and Level 1/2/3 configurable escalations.
- **Analytics & Audit Logging**: Date-range filtered KPIs, Recharts dashboards, agent performance summary, and immutable admin audit logs.

---

## Technology Stack

| Layer | Technologies |
|---|---|
| **Backend** | Java 21 LTS, Spring Boot 3.4.5, Spring Web, Spring Security, Spring Data JPA, Hibernate 6, JJWT 0.12.6, Jakarta Validation, Spring Mail, Spring Scheduling, WebSocket STOMP, Flyway, Springdoc OpenAPI, Lombok |
| **Frontend** | React 18, Vite 7, Tailwind CSS v4, React Router 7, Axios, React Context API, React Hook Form, Recharts, Lucide React, `@stomp/stompjs` |
| **Database** | MySQL 8.0, Flyway SQL migrations (`V1`, `V2`), `ddl-auto=validate` |
| **Testing & DevOps** | JUnit 5, Mockito, Spring Boot Test, MockMvc, Vitest, React Testing Library, Docker, Docker Compose, Nginx |

---

## System Architecture

```mermaid
flowchart LR
    Client["React SPA (Vite / Nginx)"] -->|HTTPS + Bearer JWT| API["Spring Boot API (/api/v1)"]
    Client <-->|WSS STOMP + JWT| WS["WebSocket Broker (/ws)"]
    API --> Sec["Spring Security + RBAC + CSRF"]
    Sec --> Domain["Services & Engines (StateMachine, SmartAssign, SLA, Escalation)"]
    Domain --> DB[("MySQL 8 (Flyway Schema)")]
    Domain --> Storage["Attachment Volume"]
    Domain --> Mail["SMTP Mail (Fault-Isolated)"]
    Scheduler["Spring Scheduler (scheduler_locks)"] --> Domain
```

For full package layout and design notes, see [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md).

---

## Database ER Diagram

Full table definitions, indexes, and constraints are documented in [docs/DATABASE_DESIGN.md](docs/DATABASE_DESIGN.md) and enforced via [V1__init_schema.sql](backend/src/main/resources/db/migration/V1__init_schema.sql).

Core entities: `roles`, `users`, `categories`, `agent_skills`, `ticket_sequences`, `tickets`, `assignments`, `ticket_status_history`, `comments`, `attachments`, `sla_policies`, `sla_tracking`, `escalation_rules`, `escalations`, `notifications`, `refresh_tokens`, `audit_logs`, `scheduler_locks`, `system_settings`.

---

## Local Installation & Setup

### Prerequisites
- Java 21 LTS
- Maven 3.9+
- Node.js 20+ & npm
- Docker & Docker Compose (or local MySQL 8)

### 1. Start MySQL 8 (Docker)
```bash
docker run -d --name opspilot-mysql \
  -e MYSQL_DATABASE=opspilot \
  -e MYSQL_USER=opspilot_user \
  -e MYSQL_PASSWORD=opspilot_dev_pass \
  -e MYSQL_ROOT_PASSWORD=root_dev_pass \
  -p 3307:3306 mysql:8.0
```
*(Port `3307` avoids conflicts with a native macOS MySQL server on `3306`; `application-dev.yml` defaults to `localhost:3307`.)*

### 2. Backend Setup
```bash
export JAVA_HOME=/opt/homebrew/opt/openjdk@21/libexec/openjdk.jdk/Contents/Home
cd backend
mvn spring-boot:run
```
- API Base URL: `http://localhost:8081/api/v1`
- Swagger UI: `http://localhost:8081/swagger-ui.html`
- OpenAPI JSON: `http://localhost:8081/v3/api-docs`
- Health Check: `http://localhost:8081/api/v1/health`

### 3. Frontend Setup
```bash
cd frontend
npm install
npm run dev
```
- App URL: `http://localhost:5173` (proxies `/api` and `/ws` to `http://localhost:8081`).

---

## Demo Account Setup (`dev` Profile Only)

Demo credentials are **never displayed on the login UI**. When the backend starts with `SPRING_PROFILES_ACTIVE=dev` and the `users` table is empty, `DevDataSeeder` seeds the following accounts and initial agent skill mappings:

| Role | Email | Password |
|---|---|---|
| `ADMIN` | `admin@opspilot.local` | `Admin@1234` |
| `AGENT` (Network/Hardware/Servers) | `agent.network@opspilot.local` | `Agent@1234` |
| `AGENT` (Email/Software/Access/Printers) | `agent.apps@opspilot.local` | `Agent@1234` |
| `EMPLOYEE` | `employee@opspilot.local` | `Employee@1234` |

In production (`prod` profile), `DevDataSeeder` does not run. Provision initial admin accounts securely via controlled database seeding or internal bootstrap tooling.

---

## Environment Variables

Copy [.env.example](.env.example) to `.env` before running Docker Compose or production deployments. Key variables:

- `SPRING_PROFILES_ACTIVE` (`dev` or `prod`)
- `DB_URL`, `MYSQL_DATABASE`, `MYSQL_USER`, `MYSQL_PASSWORD`, `MYSQL_ROOT_PASSWORD`
- `JWT_SECRET` (minimum 32 bytes / 256 bits)
- `JWT_ACCESS_EXPIRATION_MS`, `JWT_REFRESH_EXPIRATION_MS`, `JWT_REMEMBER_ME_REFRESH_EXPIRATION_MS`
- `COOKIE_SECURE` (`true` in HTTPS production), `COOKIE_SAME_SITE`
- `CORS_ALLOWED_ORIGINS` (comma-separated frontend origins)
- `STORAGE_LOCATION` (persistent directory/volume for ticket attachments)
- `MAIL_HOST`, `MAIL_PORT`, `MAIL_USERNAME`, `MAIL_PASSWORD`, `MAIL_SMTP_AUTH`, `MAIL_SMTP_STARTTLS`

---

## API Documentation

Base path: `/api/v1` (interactive docs at `/swagger-ui.html`).

| Module | Base Path | Key Operations |
|---|---|---|
| Auth | `/api/v1/auth` | `GET /csrf`, `POST /register`, `POST /login`, `POST /refresh`, `POST /logout`, `GET /me` |
| Users | `/api/v1/users` | `GET/PUT /me`, `PUT /me/password`, `PATCH /me/availability` |
| Tickets | `/api/v1/tickets` | `POST /`, `GET /`, `GET /summary`, `GET/PATCH /{id}`, `PATCH /{id}/status`, `GET /{id}/history` |
| Assignments | `/api/v1/assignments` | `POST /tickets/{id}/auto-assign`, `POST /tickets/{id}/assign`, `POST /tickets/{id}/claim`, `GET/PUT /agents/{id}/skills` |
| Categories | `/api/v1/categories` | `GET /`, `GET /all`, `POST /`, `PUT /{id}` |
| Comments | `/api/v1/tickets/{id}/comments` | `GET /`, `POST /` (public & staff-only internal notes) |
| Attachments | `/api/v1/tickets/{id}/attachments` | `GET /`, `POST /` (multipart), `GET /{attachmentId}/download` |
| SLA | `/api/v1/sla` | `GET /policies`, `PUT /policies/{priority}`, `GET /tickets/{id}`, `GET /summary` |
| Escalations | `/api/v1/escalations` | `GET /rules`, `PUT /rules/{level}`, `GET /`, `GET /tickets/{id}` |
| Notifications | `/api/v1/notifications` | `GET /`, `GET /unread-count`, `PATCH /{id}/read`, `PATCH /read-all` |
| Analytics | `/api/v1/analytics` | `GET /dashboard` (`ADMIN`), `GET /agent-me` (`AGENT`) |
| Admin | `/api/v1/admin` | `GET/POST /users`, `PUT /users/{id}`, `PATCH /users/{id}/role`, `PATCH /users/{id}/status`, `GET /agents`, `GET /audit-logs`, `GET/PUT /settings` |

---

## Testing Instructions

### Backend (JUnit 5, Mockito, MockMvc)
```bash
export JAVA_HOME=/opt/homebrew/opt/openjdk@21/libexec/openjdk.jdk/Contents/Home
mvn -f backend/pom.xml test
```
Covers JWT validation, cookie refresh rotation + reuse detection, CSRF enforcement, RBAC, Smart Assignment scoring, Ticket State Machine transitions, cross-employee isolation, internal note privacy, attachment validation, SLA calculations, escalation deduplication, email failure isolation, Analytics, Settings, and OpenAPI schema generation (`17` tests total).

### Frontend (Vitest + React Testing Library)
```bash
cd frontend
npm test
npm run build
```
Covers login validation, API error states, protected routes, role-based route blocking, ticket form validation, ticket list rendering/error handling, SLA card display, and internal note privacy (`6` tests total).

---

## Docker Compose Deployment

```bash
cp .env.example .env
# Edit .env with strong DB_PASSWORD and JWT_SECRET
docker compose up --build -d
```
- Frontend (Nginx): `http://localhost:3000`
- Backend API: `http://localhost:8081/api/v1`
- MySQL 8: `localhost:3307`

---

## Production Deployment Guide

- **Backend**: Deploy `backend/Dockerfile` to any container platform (AWS ECS, Render, Railway, Kubernetes) with `SPRING_PROFILES_ACTIVE=prod`, managed MySQL 8 (`DB_URL`), a strong `JWT_SECRET`, `COOKIE_SECURE=true`, HTTPS termination, and persistent object/volume storage (`STORAGE_LOCATION`). Flyway runs migrations automatically on startup with `ddl-auto=validate`.
- **Frontend**: Deploy `frontend/dist` to static hosting (Vercel, Netlify, S3/CloudFront) or via `frontend/Dockerfile` (Nginx). Set `VITE_API_BASE_URL` at build time to your HTTPS backend URL and include the frontend domain in `CORS_ALLOWED_ORIGINS`.
- **Health Checks & Logs**: Monitor `GET /actuator/health` and collect structured timestamped console logs (`application-prod.yml`).

---

## Screenshots

*(Add UI screenshots here after launching the application locally: Login split-screen, Employee Dashboard, Ticket Detail with SLA Countdown & Internal Notes, Agent Queue, Admin Analytics Recharts Dashboard, and SLA/Escalation Management.)*

---

## Future Enhancements

- Business-hours SLA calendars and regional holiday exclusions (via `SlaDeadlineCalculator` strategy interface).
- Cloud object storage adapter (S3/GCS) for attachments.
- SSO / OAuth2 / SAML enterprise identity provider integration.
- Exportable CSV / PDF SLA compliance reports.
- Knowledge base & AI-assisted ticket triage suggestions.
![Screenshot 1](docs/screenshots/sc1.png)
![Screenshot 2](docs/screenshots/sc2.png)
![Screenshot 3](docs/screenshots/sc3.png)
