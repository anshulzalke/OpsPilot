package com.opspilot.entity;

import com.opspilot.entity.enums.SlaStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Entity
@Table(name = "sla_tracking")
@Getter
@Setter
@NoArgsConstructor
public class SlaTracking {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ticket_id", nullable = false, unique = true)
    private Ticket ticket;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "sla_policy_id", nullable = false)
    private SlaPolicy slaPolicy;

    @Column(name = "response_due_at", nullable = false)
    private Instant responseDueAt;

    @Column(name = "resolution_due_at", nullable = false)
    private Instant resolutionDueAt;

    @Column(name = "first_response_at")
    private Instant firstResponseAt;

    @Column(name = "resolved_at")
    private Instant resolvedAt;

    @Column(name = "response_warning_sent", nullable = false)
    private boolean responseWarningSent = false;

    @Column(name = "resolution_warning_sent", nullable = false)
    private boolean resolutionWarningSent = false;

    @Column(name = "response_breached", nullable = false)
    private boolean responseBreached = false;

    @Column(name = "resolution_breached", nullable = false)
    private boolean resolutionBreached = false;

    @Enumerated(EnumType.STRING)
    @Column(name = "sla_status", nullable = false, length = 24)
    private SlaStatus slaStatus = SlaStatus.ON_TRACK;

    @Column(name = "paused_at")
    private Instant pausedAt;

    @Column(name = "total_paused_seconds", nullable = false)
    private long totalPausedSeconds = 0L;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @PrePersist
    void onCreate() {
        Instant now = Instant.now();
        this.createdAt = now;
        this.updatedAt = now;
    }

    @PreUpdate
    void onUpdate() {
        this.updatedAt = Instant.now();
    }
}
