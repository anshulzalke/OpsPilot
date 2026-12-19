# OpsPilot — Incremental Development Plan

## Phase Breakdown

### Phase 1: Architecture, Design & Project Plan (Current Phase)
- Inspect workspace and toolchain.
- Finalize modular monolith backend and feature-driven React frontend architecture.
- Define complete relational ER model, indexes, constraints, and Flyway migration strategy.
- Define security model (in-memory JWT access token, HttpOnly refresh cookie rotation, CSRF protection, server-side ownership checks).
- Establish 8-phase execution roadmap and initial setup commands.

### Phase 2: Core Infrastructure & Connectivity
- Initialize Spring Boot 3.x (Java 21 LTS) Maven project in `backend/` with required starters (`web`, `security`, `data-jpa`, `validation`, `mail`, `websocket`, `flyway-mysql`, `springdoc-openapi`).
- Configure MySQL 8 (local/Docker) and write `V1__init_schema.sql` + `V2__seed_reference_data.sql` (roles, default SLA policies, initial escalation rules, default categories, system settings).
- Initialize React + Vite + Tailwind CSS project in `frontend/` with Axios client, React Router, and `/api/v1/health` verification.
- Verify backend compilation, Flyway migration execution, frontend build, and live frontend-to-backend connectivity.

### Phase 3: Authentication, Security & User Management
- Implement `User`, `Role`, `RefreshToken`, and `AuditLog` persistence and mappers.
- Implement BCrypt password encoding, `JwtService`, `JwtAuthenticationFilter`, `CustomUserDetailsService`, and refresh token rotation with SHA-256 hashing & family reuse detection.
- Implement `AuthController` (`/register`, `/login`, `/refresh`, `/logout`, `/me`) with HttpOnly cookie + CSRF handling.
- Implement `UserController` and `AdminController` user/agent/skill management endpoints.
- Build split-layout Login page, Register page, `AuthContext`, `ProtectedRoute`, `RoleRoute`, and shared enterprise layout (dark navy sidebar, topbar, breadcrumbs, profile menu).
- Verify all three roles (`ADMIN`, `AGENT`, `EMPLOYEE`) authenticate and enforce role isolation.

### Phase 4: Ticket Lifecycle, Categories, Comments, Attachments & Smart Assignment
- Implement `Ticket`, `Category`, `Assignment`, `TicketStatusHistory`, `Comment`, `Attachment`, and `AgentSkill` modules.
- Implement `TicketNumberGenerator` (`OPS-2026-00001`), centralized `TicketStateMachineService`, and strict resource ownership checks.
- Implement `SmartAssignmentEngine` using weighted deterministic scoring (`SkillMatch + Availability - WorkloadPenalty`) with fallback to unassigned queue + admin alert.
- Implement public comments, agent/admin-only internal notes (never returned to employees), and secure local/configurable attachment storage with MIME/size validation and path traversal prevention.
- Build Employee Portal (dashboard, raise ticket, my tickets, ticket detail/conversation, attachments) and Agent Portal (assigned queue, unassigned eligible queue, status updates, replies/internal notes).

### Phase 5: SLA Management, Scheduling, Automatic Escalation & Notifications
- Implement `SlaPolicy`, `SlaTracking`, `Escalation`, `EscalationRule`, and `Notification` modules.
- Implement SLA policy calculation on ticket creation (UTC elapsed time, extensible for business hours/pause), approaching-deadline warnings, and breach detection.
- Implement multi-instance-safe Spring Scheduler jobs (`scheduler_locks`) for SLA monitoring and configurable multi-level Escalation (Level 1, 2, 3) with duplicate prevention.
- Implement real-time WebSocket STOMP notifications, persistent notification center (read/unread), and fault-isolated Spring Boot Mail email alerts.
- Integrate live SLA countdowns, notification bell/center, and Admin SLA/Escalation management screens.

### Phase 6: Analytics, Reporting, Audit Logs & UI Polish
- Implement `AnalyticsController` and optimized JPA/SQL aggregate queries with date-range filters (KPIs, time series, category/priority/status distributions, agent workload & resolution performance, SLA compliance & breach trends).
- Implement Admin Audit Log viewer and System Settings UI.
- Build Recharts dashboards, loading skeletons, empty/error states, confirmation modals, toast feedback, and responsive polish across all portals.

### Phase 7: Automated Testing, OpenAPI Documentation & Dockerization
- Backend tests: JUnit 5 + Mockito unit tests (Auth, State Machine, Smart Assignment, SLA, Escalation), `@DataJpaTest` repository tests, and `MockMvc` security/ownership/visibility integration tests.
- Frontend tests: Vitest + React Testing Library tests (Login, Protected Routes, Ticket validation, Ticket list, Role-based UI, API error handling).
- Verify Swagger/OpenAPI spec and Postman compatibility.
- Author `backend/Dockerfile`, `frontend/Dockerfile` (multi-stage Nginx), `docker-compose.yml`, `.env.example`, `.dockerignore`, and verify full-stack Docker Compose boot.

### Phase 8: Production Readiness & Documentation
- Configure production profile (`application-prod.yml`, HTTPS/CORS, health checks, structured logs, separate frontend/backend deployment readiness).
- Complete comprehensive `README.md` with architecture, ER diagram, setup instructions, environment variables, API docs, testing instructions, Docker/deployment guide, and demo account seeding guide.
- Perform end-to-end acceptance criteria audit across all 16 criteria.
