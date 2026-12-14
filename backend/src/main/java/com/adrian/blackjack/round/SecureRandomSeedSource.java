package com.adrian.blackjack.round;

import java.security.SecureRandom;
import org.springframework.stereotype.Component;

@Component
class SecureRandomSeedSource implements SeedSource {

    private final SecureRandom random = new SecureRandom();

    @Override
    public long nextSeed() {
        return random.nextLong();
    }
}
