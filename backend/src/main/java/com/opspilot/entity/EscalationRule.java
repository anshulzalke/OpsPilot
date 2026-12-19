package com.opspilot.entity;

import com.opspilot.entity.enums.EscalationTrigger;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Entity
@Table(name = "escalation_rules")
@Getter
@Setter
@NoArgsConstructor
public class EscalationRule {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "escalation_level", nullable = false, unique = true)
    private int escalationLevel;

    @Column(nullable = false, length = 120)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(name = "trigger_condition", nullable = false, length = 40)
    private EscalationTrigger triggerCondition;

    @Column(name = "delay_minutes_after_trigger", nullable = false)
    private int delayMinutesAfterTrigger = 0;

    @Column(name = "notify_assigned_agent", nullable = false)
    private boolean notifyAssignedAgent = true;

    @Column(name = "notify_admins", nullable = false)
    private boolean notifyAdmins = false;

    @Column(name = "mark_critically_escalated", nullable = false)
    private boolean markCriticallyEscalated = false;

    @Column(nullable = false)
    private boolean active = true;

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
