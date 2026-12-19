package com.opspilot.scheduler;

import com.opspilot.escalation.EscalationService;
import com.opspilot.sla.SlaService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Duration;

@Component
public class SlaAndEscalationScheduler {

    private static final Logger log = LoggerFactory.getLogger(SlaAndEscalationScheduler.class);
    private static final String LOCK_NAME = "SLA_ESCALATION_SWEEP";

    private final DistributedLockService lockService;
    private final SlaService slaService;
    private final EscalationService escalationService;

    public SlaAndEscalationScheduler(
            DistributedLockService lockService,
            SlaService slaService,
            EscalationService escalationService
    ) {
        this.lockService = lockService;
        this.slaService = slaService;
        this.escalationService = escalationService;
    }

    @Scheduled(fixedDelayString = "${opspilot.scheduler.sla-check-ms:30000}")
    public void runSlaAndEscalationSweep() {
        if (!lockService.tryAcquire(LOCK_NAME, Duration.ofSeconds(25))) {
            return;
        }
        try {
            int slaUpdates = slaService.sweepActiveSlas();
            int escalations = escalationService.evaluateEscalations();
            if (slaUpdates > 0 || escalations > 0) {
                log.info("SLA/Escalation sweep completed: slaUpdates={}, escalationsTriggered={}", slaUpdates, escalations);
            }
        } finally {
            lockService.release(LOCK_NAME);
        }
    }
}
