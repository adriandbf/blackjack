package com.adrian.blackjack.engine;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/** A shoe of cards drawn from the front. Not thread-safe. */
public final class Shoe {

    public static final int DECKS = 6; // 312 cards

    private final List<Card> cards;
    private int next;

    private Shoe(List<Card> cards) {
        this.cards = cards;
    }

    /**
     * Builds DECKS decks in fixed order (deck, then suit, then rank, each in enum order)
     * and shuffles them with {@code Collections.shuffle(cards, new Random(seed))}.
     */
    public static Shoe shuffled(long seed) {
        List<Card> cards = new ArrayList<>(DECKS * Suit.values().length * Rank.values().length);
        for (int deck = 0; deck < DECKS; deck++) {
            for (Suit suit : Suit.values()) {
                for (Rank rank : Rank.values()) {
                    cards.add(new Card(rank, suit));
                }
            }
        }
        Collections.shuffle(cards, new Random(seed));
        return new Shoe(List.copyOf(cards));
    }

    /** A stacked shoe that draws in list order (for tests). */
    public static Shoe of(List<Card> cards) {
        return new Shoe(List.copyOf(cards));
    }

    /** @throws IllegalStateException when the shoe is empty */
    public Card draw() {
        if (next >= cards.size()) {
            throw new IllegalStateException("Shoe is empty");
        }
        return cards.get(next++);
    }

    public int remaining() {
        return cards.size() - next;
    }
}
