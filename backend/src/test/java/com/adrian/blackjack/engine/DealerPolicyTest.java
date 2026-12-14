package com.adrian.blackjack.engine;

import static com.adrian.blackjack.engine.TestCards.hand;
import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class DealerPolicyTest {

    @ParameterizedTest(name = "dealer {0} hits={1}")
    @CsvSource({
            "10S 2H,    true",    // hard 12
            "10S 6H,    true",    // hard 16
            "AS 5H,     true",    // soft 16
            "10S 7H,    false",   // hard 17
            "AS 6H,     false",   // soft 17: S17 stands
            "AS 7H,     false",   // soft 18
            "10S 5H 6D, false",   // 21
    })
    void dealerDrawsToSeventeenAndStandsOnSoftSeventeen(String codes, boolean hits) {
        assertThat(DealerPolicy.shouldHit(hand(codes.split(" ")))).isEqualTo(hits);
    }
}
