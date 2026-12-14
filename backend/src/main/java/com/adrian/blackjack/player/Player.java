package com.adrian.blackjack.player;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "players")
public class Player {

    @Id
    private UUID id;

    @Column(nullable = false)
    private int chips;

    @Column(nullable = false)
    private int refills;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected Player() {
    }

    public Player(UUID id, int chips) {
        this.id = id;
        this.chips = chips;
        this.createdAt = Instant.now();
    }

    public UUID getId() {
        return id;
    }

    public int getChips() {
        return chips;
    }

    public int getRefills() {
        return refills;
    }

    public void takeChips(int amount) {
        if (amount < 0 || amount > chips) {
            throw new IllegalStateException("Cannot take " + amount + " chips from " + chips);
        }
        chips -= amount;
    }

    public void addChips(int amount) {
        if (amount < 0) {
            throw new IllegalStateException("Cannot add " + amount + " chips");
        }
        chips += amount;
    }

    public void refillTo(int amount) {
        chips = amount;
        refills++;
    }
}
