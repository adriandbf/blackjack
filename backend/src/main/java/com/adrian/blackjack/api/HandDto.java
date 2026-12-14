package com.adrian.blackjack.api;

import java.util.List;

public record HandDto(List<CardDto> cards, int value, boolean soft) {
}
