package com.adrian.blackjack.engine;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;

/** An immutable blackjack hand. Equality is based on the cards, in order. */
public final class Hand {

    private final List<Card> cards;
    private final int value;
    private final boolean soft;

    private Hand(List<Card> cards) {
        this.cards = List.copyOf(cards); // rejects null cards
        int hard = 0;
        boolean hasAce = false;
        for (Card card : this.cards) {
            hard += card.rank().hardPoints();
            hasAce |= card.rank() == Rank.ACE;
        }
        // At most one Ace can ever count as 11 (two would be 22).
        this.soft = hasAce && hard + 10 <= 21;
        this.value = soft ? hard + 10 : hard;
    }

    public static Hand of(Card... cards) {
        Objects.requireNonNull(cards, "cards");
        return new Hand(Arrays.asList(cards));
    }

    public static Hand of(List<Card> cards) {
        Objects.requireNonNull(cards, "cards");
        return new Hand(cards);
    }

    /** Returns a new hand with the card added; this hand is unchanged. */
    public Hand with(Card card) {
        Objects.requireNonNull(card, "card");
        List<Card> next = new ArrayList<>(cards.size() + 1);
        next.addAll(cards);
        next.add(card);
        return new Hand(next);
    }

    /** Unmodifiable. */
    public List<Card> cards() {
        return cards;
    }

    /** Best total: counts one Ace as 11 when that keeps the hand at 21 or less. */
    public int value() {
        return value;
    }

    /** True when an Ace is counted as 11 in {@link #value()}. */
    public boolean isSoft() {
        return soft;
    }

    /** Exactly two cards totalling 21. */
    public boolean isBlackjack() {
        return cards.size() == 2 && value == 21;
    }

    public boolean isBust() {
        return value > 21;
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof Hand other && cards.equals(other.cards);
    }

    @Override
    public int hashCode() {
        return cards.hashCode();
    }

    @Override
    public String toString() {
        return cards + "=" + (soft ? "soft " : "") + value;
    }
}