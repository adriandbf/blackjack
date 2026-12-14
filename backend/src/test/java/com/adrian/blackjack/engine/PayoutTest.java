package com.adrian.blackjack.engine;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** Payout is the chips handed back at settlement, including the stake. */
class PayoutTest {

    @ParameterizedTest(name = "{0} on stake {1} returns {2}")
    @CsvSource({
            "PLAYER_BLACKJACK, 10,  25",   // 3:2 on the smallest bet stays whole
            "PLAYER_BLACKJACK, 50,  125",
            "WIN,              50,  100",
            "DEALER_BUST,      50,  100",
            "PUSH,             50,  50",
            "LOSS,             50,  0",
            "PLAYER_BUST,      50,  0",
            "DEALER_BLACKJACK, 50,  0",
            "WIN,              100, 200",  // doubled 50 bet
    })
    void chipsReturnedIncludeTheStake(Outcome outcome, int stake, int expected) {
        assertThat(Payout.chipsReturned(outcome, stake)).isEqualTo(expected);
    }
}
