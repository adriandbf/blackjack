package com.adrian.blackjack.round;

import com.adrian.blackjack.engine.Outcome;
import com.adrian.blackjack.engine.RoundStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.Instant;
import java.util.UUID;

/** A stored round: seed + bet + (separately) its actions. The cards are rebuilt by replay. */
@Entity
@Table(name = "rounds")
public class RoundEntity {

    @Id
    private UUID id;

    @Column(name = "player_id", nullable = false, updatable = false)
    private UUID playerId;

    @Column(nullable = false, updatable = false)
    private int bet;

    @Column(nullable = false, updatable = false)
    private long seed;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private RoundStatus status;

    @Enumerated(EnumType.STRING)
    private Outcome outcome;

    private Integer payout;

    @Column(name = "rules_version", nullable = false, updatable = false)
    private short rulesVersion;

    @Version
    private int version;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Column(name = "settled_at")
    private Instant settledAt;

    protected RoundEntity() {
    }

    public RoundEntity(UUID id, UUID playerId, int bet, long seed, short rulesVersion) {
        this.id = id;
        this.playerId = playerId;
        this.bet = bet;
        this.seed = seed;
        this.rulesVersion = rulesVersion;
        this.status = RoundStatus.PLAYER_TURN;
        this.createdAt = Instant.now();
        this.updatedAt = createdAt;
    }

    /** Touch the row on every action so @Version is bumped even when only an action row is added. */
    void touch() {
        updatedAt = Instant.now();
    }

    void settle(Outcome outcome, int payout) {
        this.status = RoundStatus.SETTLED;
        this.outcome = outcome;
        this.payout = payout;
        this.settledAt = Instant.now();
    }

    public UUID getId() {
        return id;
    }

    public UUID getPlayerId() {
        return playerId;
    }

    public int getBet() {
        return bet;
    }

    /** Never expose outside the service: the seed reveals the whole shoe. */
    long getSeed() {
        return seed;
    }

    public RoundStatus getStatus() {
        return status;
    }

    public Outcome getOutcome() {
        return outcome;
    }

    public Integer getPayout() {
        return payout;
    }

    public short getRulesVersion() {
        return rulesVersion;
    }

    public int getVersion() {
        return version;
    }
}
