package com.adrian.blackjack.api;

import java.util.UUID;

public record PlayerDto(UUID id, int chips, boolean canRefill, StatsDto stats) {
}
