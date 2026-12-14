package com.adrian.blackjack.engine;

/** The four suits, in the fixed order used to build a shoe. */
public enum Suit {
    CLUBS("C"), DIAMONDS("D"), HEARTS("H"), SPADES("S");

    private final String code;

    Suit(String code) {
        this.code = code;
    }

    /** "C", "D", "H" or "S". */
    public String code() {
        return code;
    }
}
