package com.adrian.blackjack.engine;

import static com.adrian.blackjack.engine.TestCards.card;
import static com.adrian.blackjack.engine.TestCards.hand;
import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class HandTest {

    @Test
    void numberCardsCountTheirFaceValue() {
        assertThat(hand("2C", "3D", "4H").value()).isEqualTo(9);
        assertThat(hand("9S", "10C").value()).isEqualTo(19);
    }

    @Test
    void faceCardsCountTen() {
        assertThat(hand("JC", "QD").value()).isEqualTo(20);
        assertThat(hand("KH", "5S").value()).isEqualTo(15);
    }

    @ParameterizedTest(name = "{0} = {1}, soft={2}")
    @CsvSource({
            "AS 6H,       17, true",   // soft 17
            "AS 6H 10D,   17, false",  // hard 17: the ace must count as 1
            "AS 6H 8D,    15, false",  // hard 15
            "AS AH,       12, true",   // one ace as 11, one as 1
            "AS AH 9D,    21, true",
            "AS 5H 5D,    21, true",
            "AS KH KD,    21, false",
            "10S 6H,      16, false",
            "AS KH,       21, true",
    })
    void acesCountElevenUnlessThatBusts(String codes, int value, boolean soft) {
        Hand hand = hand(codes.split(" "));
        assertThat(hand.value()).isEqualTo(value);
        assertThat(hand.isSoft()).isEqualTo(soft);
    }

    @Test
    void twoCardTwentyOneIsBlackjack() {
        assertThat(hand("AS", "KH").isBlackjack()).isTrue();
        assertThat(hand("10D", "AC").isBlackjack()).isTrue();
    }

    @Test
    void threeCardTwentyOneIsNotBlackjack() {
        assertThat(hand("7S", "7H", "7D").isBlackjack()).isFalse();
        assertThat(hand("AS", "5H", "5D").isBlackjack()).isFalse();
    }

    @Test
    void twentyIsNotBlackjack() {
        assertThat(hand("KS", "QH").isBlackjack()).isFalse();
    }

    @Test
    void overTwentyOneIsBustAndNotSoft() {
        Hand hand = hand("10S", "6H", "KD");
        assertThat(hand.value()).isEqualTo(26);
        assertThat(hand.isBust()).isTrue();
        assertThat(hand.isSoft()).isFalse();
    }

    @Test
    void twentyOneIsNotBust() {
        assertThat(hand("AS", "KH", "KD").isBust()).isFalse();
    }

    @Test
    void withReturnsANewHandAndLeavesTheOriginalUnchanged() {
        Hand original = hand("5S", "6H");
        Hand extended = original.with(card("KD"));

        assertThat(original.cards()).containsExactly(card("5S"), card("6H"));
        assertThat(extended.cards()).containsExactly(card("5S"), card("6H"), card("KD"));
        assertThat(extended.value()).isEqualTo(21);
    }

    @Test
    void handsWithTheSameCardsAreEqual() {
        assertThat(hand("AS", "KH")).isEqualTo(hand("AS", "KH"));
        assertThat(hand("AS", "KH")).hasSameHashCodeAs(hand("AS", "KH"));
    }
}
