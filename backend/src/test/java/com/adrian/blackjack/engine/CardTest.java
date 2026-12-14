package com.adrian.blackjack.engine;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class CardTest {

    @Test
    void rankCodesMatchApiFormat() {
        assertThat(Rank.values()).extracting(Rank::code)
                .containsExactly("2", "3", "4", "5", "6", "7", "8", "9", "10", "J", "Q", "K", "A");
    }

    @Test
    void suitCodesMatchApiFormat() {
        assertThat(Suit.values()).extracting(Suit::code).containsExactly("C", "D", "H", "S");
    }

    @Test
    void enumOrderIsPinnedBecauseTheShoeIsBuiltInThisOrder() {
        // Reordering these enums changes every seeded shuffle and breaks replay of stored rounds.
        assertThat(Suit.values()).containsExactly(Suit.CLUBS, Suit.DIAMONDS, Suit.HEARTS, Suit.SPADES);
        assertThat(Rank.values()).containsExactly(
                Rank.TWO, Rank.THREE, Rank.FOUR, Rank.FIVE, Rank.SIX, Rank.SEVEN, Rank.EIGHT,
                Rank.NINE, Rank.TEN, Rank.JACK, Rank.QUEEN, Rank.KING, Rank.ACE);
    }

    @Test
    void cardsWithSameRankAndSuitAreEqual() {
        assertThat(new Card(Rank.ACE, Suit.SPADES)).isEqualTo(new Card(Rank.ACE, Suit.SPADES));
    }

    @Test
    void cardRejectsNulls() {
        assertThatThrownBy(() -> new Card(null, Suit.SPADES)).isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> new Card(Rank.ACE, null)).isInstanceOf(NullPointerException.class);
    }
}
