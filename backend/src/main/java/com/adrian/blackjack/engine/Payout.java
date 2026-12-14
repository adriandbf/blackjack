package com.adrian.blackjack.engine;

import java.util.Objects;

public final class Payout {

    private Payout() {
    }

    /**
     * Total chips handed back to the player, original stake included.
     * A natural pays 3:2, a win 1:1, a push returns the stake.
     * <p>
     * The 3:2 sum uses integer maths ({@code stake * 5 / 2}). It never actually rounds,
     * because bets are multiples of 10; the service and the database enforce that.
     * The engine doesn't reject other stakes itself, so betting rules stay in the service.
     *
     * @param stake total wagered (2 × bet after a double); must be positive
     */
    public static int chipsReturned(Outcome outcome, int stake) {
        Objects.requireNonNull(outcome, "outcome");
        if (stake <= 0) {
            throw new IllegalArgumentException("stake must be positive: " + stake);
        }
        return switch (outcome) {
            case PLAYER_BLACKJACK -> stake * 5 / 2;
            case WIN, DEALER_BUST -> stake * 2;
            case PUSH -> stake;
            case LOSS, PLAYER_BUST, DEALER_BLACKJACK -> 0;
        };
    }
}