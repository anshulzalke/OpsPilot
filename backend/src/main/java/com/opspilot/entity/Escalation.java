package com.opspilot.entity;

import com.opspilot.entity.enums.TicketStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Entity
@Table(name = "escalations", uniqueConstraints = {
        @UniqueConstraint(name = "uk_escalations_ticket_level", columnNames = {"ticket_id", "escalation_level"})
})
@Getter
@Setter
@NoArgsConstructor
public class Escalation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ticket_id", nullable = false)
    private Ticket ticket;

    @Column(name = "escalation_level", nullable = false)
    private int escalationLevel;

    @Column(name = "escalation_reason", nullable = false, length = 500)
    private String escalationReason;

    @Enumerated(EnumType.STRING)
    @Column(name = "previous_status", nullable = false, length = 24)
    private TicketStatus previousStatus;

    @Column(name = "triggered_by", nullable = false, length = 24)
    private String triggeredBy = "SCHEDULER";

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "notified_user_id")
    private User notifiedUser;

    @Column(name = "notification_result", nullable = false, length = 24)
    private String notificationResult = "SENT";

    @Column(name = "escalated_at", nullable = false, updatable = false)
    private Instant escalatedAt;

    @PrePersist
    void onCreate() {
        this.escalatedAt = Instant.now();
    }
}
