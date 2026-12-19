# OpsPilot — Database Design & ER Diagram

## 1. Entity-Relationship Diagram

```mermaid
erDiagram
    ROLES ||--o{ USERS : "assigned to"
    USERS ||--o{ REFRESH_TOKENS : "owns"
    USERS ||--o{ AGENT_SKILLS : "possesses"
    CATEGORIES ||--o{ AGENT_SKILLS : "mapped to"

    USERS ||--o{ TICKETS : "creates (requester)"
    USERS ||--o{ TICKETS : "handles (assigned_agent)"
    CATEGORIES ||--o{ TICKETS : "categorizes"

    TICKETS ||--o{ ASSIGNMENTS : "tracks"
    USERS ||--o{ ASSIGNMENTS : "assigned agent"
    USERS ||--o{ ASSIGNMENTS : "assigned by"

    TICKETS ||--o{ TICKET_STATUS_HISTORY : "records"
    USERS ||--o{ TICKET_STATUS_HISTORY : "changed by"

    TICKETS ||--o{ COMMENTS : "has"
    USERS ||--o{ COMMENTS : "authors"

    TICKETS ||--o{ ATTACHMENTS : "contains"
    COMMENTS ||--o{ ATTACHMENTS : "linked to"
    USERS ||--o{ ATTACHMENTS : "uploads"

    SLA_POLICIES ||--o{ SLA_TRACKING : "governs"
    TICKETS ||--|| SLA_TRACKING : "monitored by"

    TICKETS ||--o{ ESCALATIONS : "triggers"
    USERS ||--o{ ESCALATIONS : "notified"

    USERS ||--o{ NOTIFICATIONS : "receives"
    TICKETS ||--o{ NOTIFICATIONS : "references"

    USERS ||--o{ AUDIT_LOGS : "performs"

    ROLES {
        bigint id PK
        varchar name UK "ADMIN | AGENT | EMPLOYEE"
        varchar description
        timestamp created_at
        timestamp updated_at
    }

    USERS {
        bigint id PK
        varchar full_name
        varchar email UK
        varchar password_hash
        bigint role_id FK
        varchar department
        varchar job_title
        varchar phone
        boolean active
        boolean agent_available
        int max_active_tickets
        timestamp last_login_at
        timestamp created_at
        timestamp updated_at
    }

    CATEGORIES {
        bigint id PK
        varchar name UK
        varchar slug UK
        varchar description
        varchar default_priority
        boolean active
        timestamp created_at
        timestamp updated_at
    }

    AGENT_SKILLS {
        bigint id PK
        bigint agent_id FK
        bigint category_id FK
        int proficiency_level "1 to 5"
        timestamp created_at
        timestamp updated_at
    }

    TICKETS {
        bigint id PK
        varchar ticket_number UK "OPS-2026-00001"
        varchar title
        text description
        bigint category_id FK
        varchar priority "LOW | MEDIUM | HIGH | CRITICAL"
        varchar status "OPEN | ASSIGNED | IN_PROGRESS | PENDING | RESOLVED | CLOSED | REOPENED | CANCELLED"
        bigint requester_id FK
        bigint assigned_agent_id FK
        text resolution_summary
        timestamp first_responded_at
        timestamp resolved_at
        timestamp closed_at
        int reopened_count
        int escalation_level
        bigint version
        timestamp created_at
        timestamp updated_at
    }

    ASSIGNMENTS {
        bigint id PK
        bigint ticket_id FK
        bigint agent_id FK
        bigint assigned_by_id FK
        varchar assignment_type "AUTO | MANUAL | REASSIGNMENT"
        decimal score
        varchar reason
        boolean active
        timestamp assigned_at
        timestamp unassigned_at
    }

    TICKET_STATUS_HISTORY {
        bigint id PK
        bigint ticket_id FK
        varchar from_status
        varchar to_status
        bigint changed_by_id FK
        varchar reason
        timestamp changed_at
    }

    COMMENTS {
        bigint id PK
        bigint ticket_id FK
        bigint author_id FK
        text body
        boolean internal_note
        timestamp created_at
        timestamp updated_at
    }

    ATTACHMENTS {
        bigint id PK
        bigint ticket_id FK
        bigint comment_id FK
        bigint uploaded_by_id FK
        varchar original_filename
        varchar stored_filename UK
        varchar content_type
        bigint file_size
        varchar storage_path
        timestamp created_at
    }

    SLA_POLICIES {
        bigint id PK
        varchar priority UK
        int response_target_minutes
        int resolution_target_minutes
        int warning_threshold_percent
        boolean business_hours_only
        boolean active
        timestamp created_at
        timestamp updated_at
    }

    SLA_TRACKING {
        bigint id PK
        bigint ticket_id UK
        bigint sla_policy_id FK
        timestamp response_due_at
        timestamp resolution_due_at
        timestamp first_response_at
        timestamp resolved_at
        boolean response_warning_sent
        boolean resolution_warning_sent
        boolean response_breached
        boolean resolution_breached
        varchar sla_status "ON_TRACK | AT_RISK | BREACHED | MET | PAUSED"
        timestamp paused_at
        bigint total_paused_seconds
        timestamp created_at
        timestamp updated_at
    }

    ESCALATIONS {
        bigint id PK
        bigint ticket_id FK
        int escalation_level "1 | 2 | 3"
        varchar escalation_reason
        varchar previous_status
        varchar triggered_by "SCHEDULER | ADMIN"
        bigint notified_user_id FK
        varchar notification_result "SENT | FAILED | SKIPPED"
        timestamp escalated_at
    }

    ESCALATION_RULES {
        bigint id PK
        int escalation_level UK
        varchar trigger_condition "RESPONSE_BREACH | RESOLUTION_WARNING | RESOLUTION_BREACH"
        int delay_minutes_after_trigger
        boolean notify_assigned_agent
        boolean notify_admins
        boolean mark_critically_escalated
        boolean active
        timestamp created_at
        timestamp updated_at
    }

    NOTIFICATIONS {
        bigint id PK
        bigint recipient_id FK
        bigint ticket_id FK
        varchar type
        varchar title
        text message
        boolean is_read
        timestamp read_at
        boolean email_sent
        varchar email_error
        timestamp created_at
    }

    REFRESH_TOKENS {
        bigint id PK
        bigint user_id FK
        varchar token_hash UK
        varchar token_family
        timestamp expires_at
        boolean revoked
        timestamp revoked_at
        varchar replaced_by_hash
        varchar user_agent
        varchar ip_address
        timestamp created_at
    }

    AUDIT_LOGS {
        bigint id PK
        bigint actor_id FK
        varchar actor_email
        varchar action
        varchar entity_type
        varchar entity_id
        text details
        varchar ip_address
        timestamp created_at
    }
```

## 2. Supporting Operational Tables

To ensure enterprise concurrency safety and configurable operations without external infrastructure bloat:

1. **`ticket_sequences`**: `(seq_year INT PK, next_val BIGINT NOT NULL)` — guarantees thread-safe, monotonically increasing ticket numbers per year (`OPS-2026-00001`).
2. **`scheduler_locks`**: `(lock_name VARCHAR(64) PK, locked_until TIMESTAMP(6) NOT NULL, locked_by VARCHAR(128) NOT NULL)` — coordinates scheduled SLA and escalation sweeps safely across multiple application instances.
3. **`system_settings`**: `(setting_key VARCHAR(100) PK, setting_value VARCHAR(500) NOT NULL, description VARCHAR(255), updated_at TIMESTAMP(6))` — stores admin-configurable operational toggles (e.g., auto-assignment enabled, email notifications enabled, max attachment size).

## 3. Key Constraints & Indexes

- **Unique Constraints**:
  - `roles.name`, `users.email`, `categories.name`, `categories.slug`, `tickets.ticket_number`
  - `agent_skills(agent_id, category_id)`
  - `sla_policies.priority`, `sla_tracking.ticket_id`
  - `escalations(ticket_id, escalation_level)` — prevents duplicate escalations at the same level
  - `refresh_tokens.token_hash`
- **Performance Indexes**:
  - `tickets(status, priority, created_at)` — queue filtering and dashboards
  - `tickets(requester_id, created_at)` — employee "My Tickets"
  - `tickets(assigned_agent_id, status)` — agent workload calculation and queue lookup
  - `sla_tracking(sla_status, response_due_at, resolution_due_at)` — scheduler sweep queries
  - `notifications(recipient_id, is_read, created_at)` — notification center & unread badges
  - `audit_logs(action, entity_type, created_at)` — admin audit filtering
- **Flyway Strategy**:
  - `spring.jpa.hibernate.ddl-auto=validate` across all persistent environments.
  - Migrations split cleanly (`V1__init_schema.sql`, `V2__seed_reference_data.sql`, etc.).
