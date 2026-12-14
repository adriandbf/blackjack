package com.adrian.blackjack.engine;

import java.util.Objects;

public record Card(Rank rank, Suit suit) {

    public Card {
        Objects.requireNonNull(rank, "rank");
        Objects.requireNonNull(suit, "suit");
    }

    @Override
    public String toString() {
        return rank.code() + suit.code();
    }
}
