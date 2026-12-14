package com.adrian.blackjack.engine;

public enum Outcome {
    PLAYER_BLACKJACK(Result.WIN),
    WIN(Result.WIN),
    DEALER_BUST(Result.WIN),
    PUSH(Result.PUSH),
    LOSS(Result.LOSS),
    PLAYER_BUST(Result.LOSS),
    DEALER_BLACKJACK(Result.LOSS);

    private final Result result;

    Outcome(Result result) {
        this.result = result;
    }

    /** The Win/Push/Loss bucket, for stats. */
    public Result result() {
        return result;
    }

    public enum Result { WIN, PUSH, LOSS }
}
