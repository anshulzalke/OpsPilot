package com.opspilot.util;

import com.opspilot.entity.TicketSequence;
import com.opspilot.repository.TicketSequenceRepository;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Year;
import java.time.ZoneOffset;

@Component
public class TicketNumberGenerator {

    private final TicketSequenceRepository sequenceRepository;
    private final JdbcTemplate jdbcTemplate;

    public TicketNumberGenerator(TicketSequenceRepository sequenceRepository, JdbcTemplate jdbcTemplate) {
        this.sequenceRepository = sequenceRepository;
        this.jdbcTemplate = jdbcTemplate;
    }

    @Transactional
    public String nextTicketNumber() {
        int currentYear = Year.now(ZoneOffset.UTC).getValue();
        jdbcTemplate.update(
                "INSERT IGNORE INTO ticket_sequences (seq_year, next_val) VALUES (?, 1)",
                currentYear
        );
        TicketSequence seq = sequenceRepository.findByYearForUpdate(currentYear)
                .orElseThrow(() -> new IllegalStateException("Failed to lock ticket sequence for year " + currentYear));

        long currentVal = seq.getNextVal();
        seq.setNextVal(currentVal + 1);
        sequenceRepository.save(seq);

        return String.format("OPS-%d-%05d", currentYear, currentVal);
    }
}
