package com.opspilot.scheduler;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

/**
 * Coordinates scheduled background sweeps across multiple application instances
 * using the scheduler_locks MySQL table.
 */
@Service
public class DistributedLockService {

    private final JdbcTemplate jdbcTemplate;
    private final String instanceId = UUID.randomUUID().toString();

    public DistributedLockService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public boolean tryAcquire(String lockName, Duration ttl) {
        Instant now = Instant.now();
        Instant lockedUntil = now.plus(ttl);
        Timestamp nowTs = Timestamp.from(now);
        Timestamp untilTs = Timestamp.from(lockedUntil);

        jdbcTemplate.update(
                "INSERT IGNORE INTO scheduler_locks (lock_name, locked_until, locked_by) VALUES (?, ?, ?)",
                lockName, Timestamp.from(now.minusSeconds(1)), "none"
        );

        int updated = jdbcTemplate.update(
                "UPDATE scheduler_locks SET locked_until = ?, locked_by = ? WHERE lock_name = ? AND (locked_until < ? OR locked_by = ?)",
                untilTs, instanceId, lockName, nowTs, instanceId
        );
        return updated > 0;
    }

    public void release(String lockName) {
        Timestamp expired = Timestamp.from(Instant.now().minusSeconds(1));
        jdbcTemplate.update(
                "UPDATE scheduler_locks SET locked_until = ? WHERE lock_name = ? AND locked_by = ?",
                expired, lockName, instanceId
        );
    }
}
