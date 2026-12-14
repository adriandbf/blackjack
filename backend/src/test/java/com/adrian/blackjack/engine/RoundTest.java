package com.adrian.blackjack.engine;

import static com.adrian.blackjack.engine.TestCards.card;
import static com.adrian.blackjack.engine.TestCards.shoe;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.EnumSet;
import java.util.Set;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * Rounds dealt from stacked shoes. Deal order: player, dealer upcard, player, dealer hole card,
 * then player draws, then dealer draws.
 */
class RoundTest {

    private static final int BET = 50;

    private static Round deal(String... codes) {
        return Round.deal(shoe(codes), BET);
    }

    private static Hand player(Round round) {
        return round.playerHands().get(0);
    }

    private static void assertSettled(Round round, Outcome outcome, int payout) {
        assertThat(round.status()).isEqualTo(RoundStatus.SETTLED);
        assertThat(round.outcome()).contains(outcome);
        assertThat(round.payout()).hasValue(payout);
        assertThat(round.allowedActions()).isEmpty();
    }

    @Nested
    class Dealing {

        @Test
        void dealsPlayerDealerPlayerDealer() {
            Round round = deal("2C", "3D", "4H", "5S");

            assertThat(player(round).cards()).containsExactly(card("2C"), card("4H"));
            assertThat(round.dealerHand().cards()).containsExactly(card("3D"), card("5S"));
            assertThat(round.dealerUpcard()).isEqualTo(card("3D"));
        }

        @Test
        void normalDealWaitsForThePlayer() {
            Round round = deal("10H", "9S", "6D", "7C");

            assertThat(round.status()).isEqualTo(RoundStatus.PLAYER_TURN);
            assertThat(round.allowedActions()).containsExactlyInAnyOrder(Action.HIT, Action.STAND, Action.DOUBLE);
            assertThat(round.bet()).isEqualTo(BET);
            assertThat(round.stake()).isEqualTo(BET);
            assertThat(round.outcome()).isEmpty();
            assertThat(round.payout()).isEmpty();
            assertThat(round.actions()).isEmpty();
        }

        @Test
        void playerHasExactlyOneHand() {
            assertThat(deal("10H", "9S", "6D", "7C").playerHands()).hasSize(1);
        }

        @ParameterizedTest
        @ValueSource(ints = {0, -10})
        void nonPositiveBetIsRejected(int bet) {
            assertThatThrownBy(() -> Round.deal(shoe("10H", "9S", "6D", "7C"), bet))
                    .isInstanceOf(IllegalArgumentException.class);
        }
    }

    @Nested
    class PeekAndNaturals {

        @Test
        void playerNaturalSettlesImmediatelyAndPaysThreeToTwo() {
            Round round = deal("AS", "9D", "KH", "7C");

            assertSettled(round, Outcome.PLAYER_BLACKJACK, 125);
            assertThat(round.dealerHand().cards()).hasSize(2);
        }

        @Test
        void dealerBlackjackWithAceUpSettlesImmediately() {
            Round round = deal("9H", "AS", "8D", "KC");

            assertSettled(round, Outcome.DEALER_BLACKJACK, 0);
            assertThat(player(round).cards()).hasSize(2);
        }

        @Test
        void dealerBlackjackWithTenUpSettlesImmediately() {
            Round round = deal("9H", "KC", "8D", "AS");

            assertSettled(round, Outcome.DEALER_BLACKJACK, 0);
        }

        @Test
        void bothBlackjacksPush() {
            Round round = deal("AH", "AS", "KD", "QC");

            assertSettled(round, Outcome.PUSH, BET);
        }

        @Test
        void aceUpWithoutDealerBlackjackContinues() {
            Round round = deal("9H", "AS", "8D", "6C");

            assertThat(round.status()).isEqualTo(RoundStatus.PLAYER_TURN);
            assertThat(round.outcome()).isEmpty();
        }

        @Test
        void tenUpWithoutDealerBlackjackContinues() {
            Round round = deal("9H", "KS", "8D", "6C");

            assertThat(round.status()).isEqualTo(RoundStatus.PLAYER_TURN);
            assertThat(round.outcome()).isEmpty();
        }
    }

    @Nested
    class Hitting {

        @Test
        void hitAddsACardAndRemovesDouble() {
            Round round = deal("5H", "9S", "6D", "7C", "2C");

            round.apply(Action.HIT);

            assertThat(player(round).cards()).containsExactly(card("5H"), card("6D"), card("2C"));
            assertThat(round.status()).isEqualTo(RoundStatus.PLAYER_TURN);
            assertThat(round.allowedActions()).containsExactlyInAnyOrder(Action.HIT, Action.STAND);
        }

        @Test
        void bustLosesImmediatelyAndDealerDoesNotDraw() {
            Round round = deal("10H", "9S", "6D", "7C", "KC");

            round.apply(Action.HIT);

            assertSettled(round, Outcome.PLAYER_BUST, 0);
            assertThat(round.dealerHand().cards()).hasSize(2);
        }

        @Test
        void hittingToTwentyOneEndsTheTurn() {
            Round round = deal("5H", "9S", "6D", "8C", "KC");

            round.apply(Action.HIT);

            assertThat(player(round).value()).isEqualTo(21);
            assertSettled(round, Outcome.WIN, 100);
            assertThat(round.actions()).containsExactly(Action.HIT);
        }
    }

    @Nested
    class DealerPlay {

        @Test
        void dealerDrawsOnSixteen() {
            Round round = deal("10H", "10S", "8D", "6C", "5D");

            round.apply(Action.STAND);

            assertThat(round.dealerHand().cards()).containsExactly(card("10S"), card("6C"), card("5D"));
            assertSettled(round, Outcome.LOSS, 0);
        }

        @Test
        void dealerStandsOnSoftSeventeen() {
            Round round = deal("10H", "AS", "8D", "6C", "5D");

            round.apply(Action.STAND);

            assertThat(round.dealerHand().cards()).hasSize(2);
            assertSettled(round, Outcome.WIN, 100);
        }

        @Test
        void dealerHitsSoftSixteen() {
            Round round = deal("10H", "AS", "8D", "5C", "2D");

            round.apply(Action.STAND);

            assertThat(round.dealerHand().cards()).containsExactly(card("AS"), card("5C"), card("2D"));
            assertThat(round.dealerHand().value()).isEqualTo(18);
            assertSettled(round, Outcome.PUSH, BET);
        }

        @Test
        void dealerDrawsSeveralCards() {
            Round round = deal("10H", "2S", "9D", "3C", "2D", "4H", "6C");

            round.apply(Action.STAND);

            assertThat(round.dealerHand().cards()).hasSize(5);
            assertThat(round.dealerHand().value()).isEqualTo(17);
            assertSettled(round, Outcome.WIN, 100);
        }

        @Test
        void dealerBustPaysEvenMoney() {
            Round round = deal("10H", "10S", "9D", "6C", "KD");

            round.apply(Action.STAND);

            assertSettled(round, Outcome.DEALER_BUST, 100);
        }
    }

    @Nested
    class Comparing {

        @Test
        void higherTotalWins() {
            Round round = deal("10H", "10S", "9D", "8C");
            round.apply(Action.STAND);
            assertSettled(round, Outcome.WIN, 100);
        }

        @Test
        void lowerTotalLoses() {
            Round round = deal("10H", "10S", "7D", "8C");
            round.apply(Action.STAND);
            assertSettled(round, Outcome.LOSS, 0);
        }

        @Test
        void equalTotalsPush() {
            Round round = deal("10H", "10S", "8D", "8C");
            round.apply(Action.STAND);
            assertSettled(round, Outcome.PUSH, BET);
        }

        @Test
        void multiCardTwentyOnesPush() {
            Round round = deal("5H", "7S", "6D", "4C", "KD", "QC");

            round.apply(Action.HIT);

            assertThat(round.dealerHand().value()).isEqualTo(21);
            assertSettled(round, Outcome.PUSH, BET);
        }
    }

    @Nested
    class Doubling {

        @Test
        void doubleDrawsOneCardDoublesTheStakeAndEndsTheTurn() {
            Round round = deal("5H", "10S", "6D", "8C", "9C");

            round.apply(Action.DOUBLE);

            assertThat(player(round).cards()).containsExactly(card("5H"), card("6D"), card("9C"));
            assertThat(round.bet()).isEqualTo(BET);
            assertThat(round.stake()).isEqualTo(2 * BET);
            assertThat(round.actions()).containsExactly(Action.DOUBLE);
            assertSettled(round, Outcome.WIN, 200);
        }

        @Test
        void doubledWinAgainstDealerBustPaysOnTheDoubledStake() {
            Round round = deal("5H", "9S", "6D", "7C", "9C", "KD");

            round.apply(Action.DOUBLE);

            assertSettled(round, Outcome.DEALER_BUST, 200);
        }

        @Test
        void doubleIntoBustLosesTheDoubledStakeAndDealerDoesNotDraw() {
            Round round = deal("10H", "9S", "6D", "8C", "KC");

            round.apply(Action.DOUBLE);

            assertThat(round.stake()).isEqualTo(2 * BET);
            assertThat(round.dealerHand().cards()).hasSize(2);
            assertSettled(round, Outcome.PLAYER_BUST, 0);
        }

        @Test
        void doubledPushReturnsTheDoubledStake() {
            Round round = deal("5H", "10S", "4D", "8C", "9C");

            round.apply(Action.DOUBLE);

            assertSettled(round, Outcome.PUSH, 2 * BET);
        }

        @Test
        void doubleOnASoftHand() {
            Round round = deal("AH", "9S", "5D", "8C", "3C");

            round.apply(Action.DOUBLE);

            assertThat(player(round).value()).isEqualTo(19);
            assertSettled(round, Outcome.WIN, 200);
        }
    }

    @Nested
    class IllegalActions {

        @Test
        void doubleAfterHitIsRefusedAndChangesNothing() {
            Round round = deal("5H", "9S", "6D", "7C", "2C", "KD");
            round.apply(Action.HIT);

            assertThatThrownBy(() -> round.apply(Action.DOUBLE)).isInstanceOf(IllegalActionException.class);

            assertThat(player(round).cards()).hasSize(3);
            assertThat(round.dealerHand().cards()).hasSize(2);
            assertThat(round.actions()).containsExactly(Action.HIT);
            assertThat(round.stake()).isEqualTo(BET);
            assertThat(round.status()).isEqualTo(RoundStatus.PLAYER_TURN);
        }

        @ParameterizedTest
        @EnumSource(Action.class)
        void noActionAfterANatural(Action action) {
            Round round = deal("AS", "9D", "KH", "7C", "5D");

            assertThatThrownBy(() -> round.apply(action)).isInstanceOf(IllegalActionException.class);

            assertThat(player(round).cards()).hasSize(2);
            assertSettled(round, Outcome.PLAYER_BLACKJACK, 125);
        }

        @Test
        void noActionAfterABust() {
            Round round = deal("10H", "9S", "6D", "7C", "KC", "2D");
            round.apply(Action.HIT);

            assertThatThrownBy(() -> round.apply(Action.HIT)).isInstanceOf(IllegalActionException.class);

            assertThat(player(round).cards()).hasSize(3);
            assertSettled(round, Outcome.PLAYER_BUST, 0);
        }

        @Test
        void noActionAfterStanding() {
            Round round = deal("10H", "10S", "9D", "8C", "2D");
            round.apply(Action.STAND);

            assertThatThrownBy(() -> round.apply(Action.STAND)).isInstanceOf(IllegalActionException.class);

            assertThat(round.actions()).containsExactly(Action.STAND);
            assertSettled(round, Outcome.WIN, 100);
        }

        @Test
        void nullActionIsRejected() {
            Round round = deal("10H", "9S", "6D", "7C");

            assertThatThrownBy(() -> round.apply(null)).isInstanceOf(NullPointerException.class);
        }
    }

    @Nested
    class Robustness {

        @Test
        void settledAllowedActionsIsAnEmptyEnumSet() {
            Round round = deal("AS", "9D", "KH", "7C");

            Set<Action> allowed = round.allowedActions();

            assertThat(allowed).isInstanceOf(EnumSet.class).isEmpty();
            assertThatCode(() -> EnumSet.copyOf(allowed)).doesNotThrowAnyException();
        }

        @Test
        void changingTheReturnedSetDoesNotChangeTheRound() {
            Round round = deal("5H", "10S", "6D", "8C", "9C");

            round.allowedActions().remove(Action.DOUBLE);

            assertThat(round.allowedActions()).contains(Action.DOUBLE);
            assertThatCode(() -> round.apply(Action.DOUBLE)).doesNotThrowAnyException();
        }

        @Test
        void failedPlayerDrawOnHitLeavesRoundUnchanged() {
            Round round = deal("5H", "9S", "6D", "7C");

            assertThatThrownBy(() -> round.apply(Action.HIT)).isInstanceOf(IllegalStateException.class);

            assertUnchangedAfterDeal(round);
        }

        @Test
        void failedPlayerDrawOnDoubleLeavesRoundUnchanged() {
            Round round = deal("5H", "9S", "6D", "7C");

            assertThatThrownBy(() -> round.apply(Action.DOUBLE)).isInstanceOf(IllegalStateException.class);

            assertUnchangedAfterDeal(round);
        }

        private void assertUnchangedAfterDeal(Round round) {
            assertThat(round.actions()).isEmpty();
            assertThat(round.stake()).isEqualTo(BET);
            assertThat(player(round).cards()).hasSize(2);
            assertThat(round.dealerHand().cards()).hasSize(2);
            assertThat(round.status()).isEqualTo(RoundStatus.PLAYER_TURN);
            assertThat(round.allowedActions()).containsExactlyInAnyOrder(Action.HIT, Action.STAND, Action.DOUBLE);
        }

        @Test
        void rulesVersionIsOne() {
            // Bump deliberately (and edit this test) for any rule change that alters replay results.
            assertThat(Round.RULES_VERSION).isEqualTo((short) 1);
        }
    }

    @Test
    void actionsAreRecordedInOrderWithoutDealerDraws() {
        Round round = deal("2H", "9S", "3D", "8C", "2C", "3C");

        round.apply(Action.HIT);
        round.apply(Action.HIT);
        round.apply(Action.STAND);

        assertThat(player(round).value()).isEqualTo(10);
        assertThat(round.actions()).containsExactly(Action.HIT, Action.HIT, Action.STAND);
        assertSettled(round, Outcome.LOSS, 0);
    }
}
