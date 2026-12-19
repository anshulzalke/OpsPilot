package com.opspilot.sla;

import com.opspilot.entity.SlaPolicy;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

@Component
public class UtcElapsedSlaDeadlineCalculator implements SlaDeadlineCalculator {

    @Override
    public Instant calculateDeadline(Instant startUtc, int targetMinutes, SlaPolicy policy) {
        return startUtc.plus(targetMinutes, ChronoUnit.MINUTES);
    }
}
