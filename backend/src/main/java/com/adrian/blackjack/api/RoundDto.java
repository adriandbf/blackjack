package com.adrian.blackjack.api;

import com.adrian.blackjack.engine.Action;
import com.adrian.blackjack.engine.Outcome;
import com.adrian.blackjack.engine.RoundStatus;
import java.util.List;
import java.util.UUID;

/** outcome and payout are null until the round is SETTLED. There is deliberately no seed field. */
public record RoundDto(
        UUID id,
        RoundStatus status,
        int version,
        int bet,
        int stake,
        List<HandDto> playerHands,
        DealerDto dealer,
        List<Action> allowedActions,
        Outcome outcome,
        Integer payout,
        int chips) {
}
