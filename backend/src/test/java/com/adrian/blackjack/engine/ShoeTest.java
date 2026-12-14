package com.adrian.blackjack.engine;

import static com.adrian.blackjack.engine.TestCards.card;
import static com.adrian.blackjack.engine.TestCards.shoe;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

class ShoeTest {

    private static List<Card> drawAll(Shoe shoe) {
        List<Card> drawn = new ArrayList<>();
        while (shoe.remaining() > 0) {
            drawn.add(shoe.draw());
        }
        return drawn;
    }

    @Test
    void shuffledShoeHasSixDecks() {
        List<Card> cards = drawAll(Shoe.shuffled(42L));

        assertThat(Shoe.DECKS).isEqualTo(6);
        assertThat(cards).hasSize(312);

        Map<Card, Long> perCard = cards.stream().collect(Collectors.groupingBy(Function.identity(), Collectors.counting()));
        assertThat(perCard).hasSize(52);
        assertThat(perCard.values()).allMatch(count -> count == 6);

        Map<Rank, Long> perRank = cards.stream().collect(Collectors.groupingBy(Card::rank, Collectors.counting()));
        assertThat(perRank.values()).hasSize(13).allMatch(count -> count == 24);

        Map<Suit, Long> perSuit = cards.stream().collect(Collectors.groupingBy(Card::suit, Collectors.counting()));
        assertThat(perSuit.values()).hasSize(4).allMatch(count -> count == 78);
    }

    @Test
    void sameSeedGivesSameOrder() {
        assertThat(drawAll(Shoe.shuffled(7L))).isEqualTo(drawAll(Shoe.shuffled(7L)));
    }

    @Test
    void differentSeedsGiveDifferentOrders() {
        assertThat(drawAll(Shoe.shuffled(1L))).isNotEqualTo(drawAll(Shoe.shuffled(2L)));
    }

    @Test
    void shuffleMatchesTheDocumentedAlgorithm() {
        // Build deck by deck, suit by suit, rank by rank (enum order), then Collections.shuffle(new Random(seed)).
        // Changing this silently breaks replay of every stored round.
        long seed = 123_456_789L;
        List<Card> expected = new ArrayList<>();
        for (int deck = 0; deck < 6; deck++) {
            for (Suit suit : Suit.values()) {
                for (Rank rank : Rank.values()) {
                    expected.add(new Card(rank, suit));
                }
            }
        }
        Collections.shuffle(expected, new Random(seed));

        assertThat(drawAll(Shoe.shuffled(seed))).isEqualTo(expected);
    }

    @Test
    void stackedShoeDrawsInListOrder() {
        Shoe shoe = shoe("AS", "10H", "2C");

        assertThat(shoe.remaining()).isEqualTo(3);
        assertThat(shoe.draw()).isEqualTo(card("AS"));
        assertThat(shoe.remaining()).isEqualTo(2);
        assertThat(shoe.draw()).isEqualTo(card("10H"));
        assertThat(shoe.draw()).isEqualTo(card("2C"));
        assertThat(shoe.remaining()).isZero();
    }

    @Test
    void drawingFromAnEmptyShoeThrows() {
        Shoe shoe = shoe("AS");
        shoe.draw();

        assertThatThrownBy(shoe::draw).isInstanceOf(IllegalStateException.class);
    }
}
