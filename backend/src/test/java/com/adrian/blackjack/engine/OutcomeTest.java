package com.adrian.blackjack.engine;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class OutcomeTest {

    @ParameterizedTest(name = "{0} counts as {1}")
    @CsvSource({
            "PLAYER_BLACKJACK, WIN",
            "WIN,              WIN",
            "DEALER_BUST,      WIN",
            "PUSH,             PUSH",
            "LOSS,             LOSS",
            "PLAYER_BUST,      LOSS",
            "DEALER_BLACKJACK, LOSS",
    })
    void outcomesMapToStatsBuckets(Outcome outcome, Outcome.Result result) {
        assertThat(outcome.result()).isEqualTo(result);
    }

    @Test
    void everyOutcomeIsCoveredAbove() {
        assertThat(Outcome.values()).hasSize(7);
    }
}
