package com.adrian.blackjack;

/** Table limits and chip rules (PLAN.md section 2). Card rules live in the engine. */
public final class TableRules {

    public static final int MIN_BET = 10;
    public static final int MAX_BET = 500;
    public static final int BET_STEP = 10;
    public static final int STARTING_CHIPS = 1000;

    private TableRules() {
    }
}
