package com.adrian.blackjack.engine;

import java.util.Objects;

/** The table's dealer rule. Only one rule exists, so it is checked through a static method. */
public enum DealerPolicy {
    /** Dealer hits 16 or less and stands on every 17, soft 17 included. */
    STANDS_ON_SOFT_17;

    public static boolean shouldHit(Hand dealer) {
        Objects.requireNonNull(dealer, "dealer");
        return dealer.value() < 17;
    }
}