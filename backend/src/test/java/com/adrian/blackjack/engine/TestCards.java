package com.adrian.blackjack.engine;

import java.util.Arrays;
import java.util.List;

/** Builds cards from the same codes the API uses: rank code + suit code, e.g. "AS", "10H", "QC". */
final class TestCards {

    private TestCards() {}

    static Card card(String code) {
        String rankCode = code.substring(0, code.length() - 1);
        String suitCode = code.substring(code.length() - 1);
        Rank rank = Arrays.stream(Rank.values())
                .filter(r -> r.code().equals(rankCode))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Unknown rank in " + code));
        Suit suit = Arrays.stream(Suit.values())
                .filter(s -> s.code().equals(suitCode))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Unknown suit in " + code));
        return new Card(rank, suit);
    }

    static List<Card> cards(String... codes) {
        return Arrays.stream(codes).map(TestCards::card).toList();
    }

    static Hand hand(String... codes) {
        return Hand.of(cards(codes));
    }

    /** A stacked shoe. Deal order is player, dealer upcard, player, dealer hole, then draws in order. */
    static Shoe shoe(String... codes) {
        return Shoe.of(cards(codes));
    }
}
