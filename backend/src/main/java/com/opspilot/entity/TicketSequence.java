package com.opspilot.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "ticket_sequences")
@Getter
@Setter
@NoArgsConstructor
public class TicketSequence {

    @Id
    @Column(name = "seq_year")
    private Integer seqYear;

    @Column(name = "next_val", nullable = false)
    private Long nextVal;
}
