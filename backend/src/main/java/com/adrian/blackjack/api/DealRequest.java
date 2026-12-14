package com.adrian.blackjack.api;

import static com.adrian.blackjack.TableRules.BET_STEP;
import static com.adrian.blackjack.TableRules.MAX_BET;
import static com.adrian.blackjack.TableRules.MIN_BET;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record DealRequest(@NotNull @Min(MIN_BET) @Max(MAX_BET) Integer bet) {

    @JsonIgnore
    @AssertTrue(message = "must be a multiple of " + BET_STEP)
    public boolean isMultipleOfStep() {
        return bet == null || bet % BET_STEP == 0;
    }
}
