package com.adrian.blackjack.round;

/** Where shoe seeds come from. Tests replace it with fixed seeds. */
@FunctionalInterface
public interface SeedSource {
    long nextSeed();
}
