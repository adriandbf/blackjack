package com.adrian.blackjack.round;

import java.io.Serializable;
import java.util.Objects;
import java.util.UUID;

/** Primary key of round_actions: (round_id, seq). */
public class RoundActionId implements Serializable {

    private UUID roundId;
    private short seq;

    protected RoundActionId() {
    }

    public RoundActionId(UUID roundId, short seq) {
        this.roundId = roundId;
        this.seq = seq;
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof RoundActionId other && seq == other.seq && Objects.equals(roundId, other.roundId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(roundId, seq);
    }
}
