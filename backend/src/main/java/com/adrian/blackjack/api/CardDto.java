package com.adrian.blackjack.api;

import com.adrian.blackjack.engine.Card;
import com.fasterxml.jackson.annotation.JsonInclude;

/** A visible card {"rank":"A","suit":"S"}, or the placeholder {"hidden":true}. Nothing else. */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record CardDto(String rank, String suit, Boolean hidden) {

    public static final CardDto HIDDEN = new CardDto(null, null, true);

    public static CardDto of(Card card) {
        return new CardDto(card.rank().code(), card.suit().code(), null);
    }
}
