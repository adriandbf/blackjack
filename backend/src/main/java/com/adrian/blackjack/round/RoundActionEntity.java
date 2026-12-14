package com.adrian.blackjack.round;

import com.adrian.blackjack.engine.Action;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/** One player action. Always inserted with persist(), so a duplicate (round_id, seq) fails instead of merging. */
@Entity
@Table(name = "round_actions")
@IdClass(RoundActionId.class)
public class RoundActionEntity {

    @Id
    @Column(name = "round_id")
    private UUID roundId;

    @Id
    private short seq;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Action action;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected RoundActionEntity() {
    }

    public RoundActionEntity(UUID roundId, short seq, Action action) {
        this.roundId = roundId;
        this.seq = seq;
        this.action = action;
        this.createdAt = Instant.now();
    }

    public Action getAction() {
        return action;
    }
}
