package com.opspilot.sla;

import com.opspilot.entity.SlaPolicy;

import java.time.Instant;

/**
 * Strategy interface for computing SLA deadlines from a start timestamp and policy.
 * Default implementation uses elapsed UTC minutes; future implementations can apply
 * business-hours calendars and holiday exclusions without modifying SLA tracking logic.
 */
public interface SlaDeadlineCalculator {

    Instant calculateDeadline(Instant startUtc, int targetMinutes, SlaPolicy policy);
}
