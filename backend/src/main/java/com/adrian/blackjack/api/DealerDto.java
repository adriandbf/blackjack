package com.adrian.blackjack.api;

import java.util.List;

/** While the player acts, cards = [upcard, hidden] and value = the upcard's value. */
public record DealerDto(List<CardDto> cards, int value) {
}
