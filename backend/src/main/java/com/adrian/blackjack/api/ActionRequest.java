package com.adrian.blackjack.api;

import com.adrian.blackjack.engine.Action;
import jakarta.validation.constraints.NotNull;

/** An unknown action fails JSON parsing, which the handler reports as 400. */
public record ActionRequest(@NotNull Action action, @NotNull Integer expectedVersion) {
}
