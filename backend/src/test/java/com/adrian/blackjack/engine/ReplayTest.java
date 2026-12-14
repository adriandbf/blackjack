package com.adrian.blackjack.engine;

import static com.adrian.blackjack.engine.TestCards.cards;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Replay from seed + actions. Seeds were found once with an independent copy of the documented shuffle
 * (see ShoeTest#shuffleMatchesTheDocumentedAlgorithm) and are hard-coded so the expected cards are pinned.
 */
class ReplayTest {

    private static final int BET = 50;

    /** Seed 2 deals player 2D KD, dealer 5H 7C; then the shoe continues 3C 3S 3S QC. */
    private static final long SEED_HIT_STAND = 2L;

    /** Seed 11 deals player 6S 2H, dealer 4H 8D; then the shoe continues 10D KC KS 5H. */
    private static final long SEED_DOUBLE = 11L;

    private static void assertSameState(Round actual, Round expected) {
        assertThat(actual.playerHands()).isEqualTo(expected.playerHands());
        assertThat(actual.dealerHand()).isEqualTo(expected.dealerHand());
        assertThat(actual.status()).isEqualTo(expected.status());
        assertThat(actual.outcome()).isEqualTo(expected.outcome());
        assertThat(actual.payout()).isEqualTo(expected.payout());
        assertThat(actual.stake()).isEqualTo(expected.stake());
        assertThat(actual.actions()).isEqualTo(expected.actions());
    }

    @Test
    void replayWithNoActionsMatchesAFreshDeal() {
        Round replayed = Round.replay(SEED_HIT_STAND, BET, List.of());
        Round dealt = Round.deal(Shoe.shuffled(SEED_HIT_STAND), BET);

        assertSameState(replayed, dealt);
    }

    @Test
    void seedDealsTheExpectedCards() {
        Round round = Round.replay(SEED_HIT_STAND, BET, List.of());

        assertThat(round.playerHands().get(0).cards()).isEqualTo(cards("2D", "KD"));
        assertThat(round.dealerHand().cards()).isEqualTo(cards("5H", "7C"));
        assertThat(round.status()).isEqualTo(RoundStatus.PLAYER_TURN);
    }

    @Test
    void replayAppliesActionsInOrder() {
        Round round = Round.replay(SEED_HIT_STAND, BET, List.of(Action.HIT, Action.STAND));

        assertThat(round.playerHands().get(0).cards()).isEqualTo(cards("2D", "KD", "3C"));
        // The same card twice: six decks.
        assertThat(round.dealerHand().cards()).isEqualTo(cards("5H", "7C", "3S", "3S"));
        assertThat(round.status()).isEqualTo(RoundStatus.SETTLED);
        assertThat(round.outcome()).contains(Outcome.LOSS);
        assertThat(round.payout()).hasValue(0);
        assertThat(round.actions()).containsExactly(Action.HIT, Action.STAND);
    }

    @Test
    void replayingTwiceGivesIdenticalState() {
        List<Action> actions = List.of(Action.HIT, Action.STAND);

        assertSameState(
                Round.replay(SEED_HIT_STAND, BET, actions),
                Round.replay(SEED_HIT_STAND, BET, actions));
    }

    @Test
    void replayMatchesLivePlay() {
        Round live = Round.deal(Shoe.shuffled(SEED_HIT_STAND), BET);
        live.apply(Action.HIT);
        live.apply(Action.STAND);

        assertSameState(Round.replay(SEED_HIT_STAND, BET, List.of(Action.HIT, Action.STAND)), live);
    }

    @Test
    void replayOfADouble() {
        Round round = Round.replay(SEED_DOUBLE, BET, List.of(Action.DOUBLE));

        assertThat(round.playerHands().get(0).cards()).isEqualTo(cards("6S", "2H", "10D"));
        assertThat(round.dealerHand().cards()).isEqualTo(cards("4H", "8D", "KC"));
        assertThat(round.stake()).isEqualTo(2 * BET);
        assertThat(round.outcome()).contains(Outcome.DEALER_BUST);
        assertThat(round.payout()).hasValue(4 * BET);
    }

    @Test
    void impossibleHistoryIsRejected() {
        assertThatThrownBy(() -> Round.replay(SEED_HIT_STAND, BET, List.of(Action.STAND, Action.HIT)))
                .isInstanceOf(IllegalActionException.class);
    }
}
