package com.adrian.blackjack.engine;

/** The thirteen ranks, in the fixed order used to build a shoe. */
public enum Rank {
    TWO("2", 2), THREE("3", 3), FOUR("4", 4), FIVE("5", 5), SIX("6", 6),
    SEVEN("7", 7), EIGHT("8", 8), NINE("9", 9), TEN("10", 10),
    JACK("J", 10), QUEEN("Q", 10), KING("K", 10), ACE("A", 1);

    private final String code;
    private final int hardPoints;

    Rank(String code, int hardPoints) {
        this.code = code;
        this.hardPoints = hardPoints;
    }

    /** "2".."10", "J", "Q", "K" or "A". */
    public String code() {
        return code;
    }

    /** Blackjack points with an Ace counted as 1; Hand decides when an Ace is worth 11. */
    int hardPoints() {
        return hardPoints;
    }
}
