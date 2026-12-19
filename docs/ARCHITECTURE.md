# OpsPilot — System Architecture & Project Structure

## 1. Architectural Overview

OpsPilot is designed as a **modular monolith** using **Spring Boot 3.x (Java 21 LTS)** on the backend, **React (Vite + Tailwind CSS)** on the frontend, and **MySQL 8** with **Flyway** migrations for persistent storage.

### High-Level Architecture

```text
+-------------------------------------------------------------------+
|                        Client Tier (Browser)                      |
|  React 18 + Vite + Tailwind CSS + React Router + Recharts + STOMP |
|  - Access Token kept in React memory (no localStorage tokens)     |
|  - HttpOnly Refresh Token Cookie + CSRF Double-Submit Token       |
+-------------------------------+-----------------------------------+
                                | HTTPS / WSS
                                v
+-------------------------------------------------------------------+
|                     API & Security Gateway                        |
|  Spring Security Filter Chain + CORS + Rate/Input Validation      |
|  - JwtAuthenticationFilter (Bearer Access Token validation)       |
|  - Method-level @PreAuthorize + Ownership/Access Guards           |
|  - Global @RestControllerAdvice Error Handling                    |
+-------------------------------+-----------------------------------+
                                |
          +---------------------+---------------------+
          |                                           |
          v                                           v
+---------------------------+           +---------------------------+
|   REST Controllers        |           |   WebSocket / STOMP       |
|   (/api/v1/*)             |           |   (/ws with JWT Auth)     |
|   - Auth, User, Ticket    |           |   - /user/queue/notifs    |
|   - Assignment, Category  |           |   - Real-time Alerts      |
|   - SLA, Escalation       |           +---------------------------+
|   - Comment, Attachment   |
|   - Notification          |
|   - Analytics, Admin      |
+-------------+-------------+
              |
              v
+-------------------------------------------------------------------+
|                   Modular Service & Domain Layer                  |
|  +-----------------+  +--------------------+  +----------------+  |
|  | TicketLifecycle |  | SmartAssignment    |  | SlaEngine      |  |
|  | State Machine   |  | Scoring Engine     |  | & Scheduler    |  |
|  +-----------------+  +--------------------+  +----------------+  |
|  +-----------------+  +--------------------+  +----------------+  |
|  | Escalation      |  | Notification       |  | AuditLogger    |  |
|  | Rule Processor  |  | (InApp+WS+Email)   |  | (Async/Tx)     |  |
|  +-----------------+  +--------------------+  +----------------+  |
+-------------+---------------------------------------+-------------+
              |                                       |
              v                                       v
+---------------------------+           +---------------------------+
|   Spring Data JPA / MySQL |           |   File Storage (Local/    |
|   - Flyway Managed Schema |           |   Configurable Volume)    |
|   - Indexed Queries       |           |   - UUID filenames        |
|   - DB Scheduler Locks    |           |   - Path traversal guard  |
+---------------------------+           +---------------------------+
```

## 2. Core Architectural Principles

1. **Strict Layer Separation**: Controllers handle HTTP parsing, validation, and DTO serialization only. Business logic resides in services and domain engines (`assignment`, `sla`, `escalation`, `audit`, `notification`).
2. **DTO Boundary**: JPA entities are never exposed directly in REST responses or accepted in request bodies. Dedicated request/response DTOs and mappers are used across all endpoints.
3. **Centralized State Machine**: All ticket status transitions pass through `TicketStateMachineService` to enforce valid transitions, role permissions, and mandatory `TicketStatusHistory` persistence.
4. **Security by Default**:
   - Passwords hashed with BCrypt.
   - Refresh tokens stored as SHA-256 hashes with token family rotation and reuse detection.
   - Short-lived JWT access tokens held in memory on the client.
   - Server-side `SecurityContext` is the single source of truth for identity and roles; resource ownership checks prevent cross-employee ticket access and unauthorized agent/admin actions.
   - Internal agent notes are strictly filtered out of employee-facing DTOs and endpoints.
5. **Failure-Isolated Side Effects**: Email dispatch (`Spring Boot Mail`) and non-critical notifications execute safely so SMTP failures never roll back committed ticket or SLA transactions.
6. **Multi-Instance Safe Scheduling**: Background SLA and escalation checks use a database-backed distributed lock (`scheduler_locks`) and idempotent unique constraints (`(ticket_id, escalation_level)`) to prevent overlapping runs or duplicate escalations.

## 3. Repository & Folder Structure

```text
OpsPilot/
├── docs/
│   ├── ARCHITECTURE.md
│   ├── DATABASE_DESIGN.md
│   └── DEVELOPMENT_PLAN.md
├── backend/
│   ├── pom.xml
│   ├── Dockerfile
│   └── src/
│       ├── main/
│       │   ├── java/com/opspilot/
│       │   │   ├── OpsPilotApplication.java
│       │   │   ├── config/          # Security, CORS, OpenAPI, WebSocket, Async, Storage config
│       │   │   ├── controller/      # REST controllers under /api/v1
│       │   │   ├── dto/
│       │   │   │   ├── common/      # ApiResponse, PageResponse, ErrorResponse
│       │   │   │   ├── request/     # Validated request payloads
│       │   │   │   └── response/    # Read-only API projections
│       │   │   ├── entity/          # JPA entities & enums
│       │   │   ├── repository/      # Spring Data JPA repositories & aggregate queries
│       │   │   ├── service/         # Service interfaces
│       │   │   ├── service/impl/    # Service implementations
│       │   │   ├── security/        # JwtService, JwtFilter, UserDetails, Ownership checks
│       │   │   ├── exception/       # Custom exceptions & @RestControllerAdvice
│       │   │   ├── mapper/          # Entity <-> DTO mappers
│       │   │   ├── scheduler/       # Distributed lock + SLA/Escalation scheduled jobs
│       │   │   ├── notification/    # In-app, WebSocket STOMP, and Email dispatchers
│       │   │   ├── assignment/      # Weighted deterministic agent scoring engine
│       │   │   ├── sla/             # SLA deadline calculator & compliance evaluator
│       │   │   ├── escalation/      # Configurable multi-level escalation processor
│       │   │   ├── audit/           # Audit event recorder
│       │   │   └── util/            # TicketNumberGenerator, FileStorageUtil, HashUtil
│       │   └── resources/
│       │       ├── application.yml
│       │       ├── application-dev.yml
│       │       ├── application-prod.yml
│       │       └── db/migration/    # Flyway SQL scripts (V1__, V2__, ...)
│       └── test/
│           └── java/com/opspilot/   # Unit, Slice, MockMvc, and Integration tests
├── frontend/
│   ├── package.json
│   ├── vite.config.js
│   ├── tailwind.config.js
│   ├── Dockerfile
│   ├── nginx.conf
│   └── src/
│       ├── assets/
│       ├── components/              # Reusable enterprise UI primitives
│       ├── layouts/                 # Sidebar, TopNavbar, Breadcrumbs, AuthLayout
│       ├── pages/                   # Route-level page components
│       ├── features/
│       │   ├── auth/
│       │   ├── employee/
│       │   ├── agent/
│       │   ├── admin/
│       │   ├── tickets/
│       │   ├── notifications/
│       │   └── analytics/
│       ├── services/                # Centralized Axios client & API modules
│       ├── hooks/
│       ├── context/                 # AuthContext, NotificationContext, ToastContext
│       ├── routes/                  # ProtectedRoute, RoleGuard, Router config
│       ├── utils/
│       └── constants/
├── docker-compose.yml
├── .env.example
├── .dockerignore
└── README.md
```

## 4. API Modules (`/api/v1`)

| Controller | Base Route | Primary Responsibility |
|---|---|---|
| `AuthController` | `/api/v1/auth` | Register, login, refresh token rotation, logout, `/me` |
| `UserController` | `/api/v1/users` | User profile, password update, agent availability |
| `TicketController` | `/api/v1/tickets` | Ticket CRUD, search/filter/paginate, status transitions, history |
| `AssignmentController` | `/api/v1/assignments` | Manual assignment, reassignment, auto-assign trigger, assignment log |
| `CategoryController` | `/api/v1/categories` | Category listing and admin category management |
| `SlaController` | `/api/v1/sla` | SLA policy configuration and ticket SLA tracking status |
| `EscalationController` | `/api/v1/escalations` | Escalation rules config and escalation event logs |
| `CommentController` | `/api/v1/tickets/{ticketId}/comments` | Public replies and agent/admin-only internal notes |
| `AttachmentController` | `/api/v1/tickets/{ticketId}/attachments` | Secure multipart upload and authorized download |
| `NotificationController` | `/api/v1/notifications` | Notification feed, unread count, mark read/all read |
| `AnalyticsController` | `/api/v1/analytics` | KPIs, time-series, breakdowns, agent metrics with date filters |
| `AdminController` | `/api/v1/admin` | User/agent/skill management, audit logs, system settings |
