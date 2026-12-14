package com.adrian.blackjack.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;
import org.junit.jupiter.api.Test;

class PlayerApiTest extends ApiTestBase {

    @Test
    void refillIsRejectedWhileChipsCoverTheMinimumBet() throws Exception {
        UUID player = createPlayer();
        setChips(player, 10);

        getPlayer(player).andExpect(jsonPath("$.canRefill").value(false));
        refill(player).andExpect(status().isConflict());
        getPlayer(player).andExpect(jsonPath("$.chips").value(10));
    }

    @Test
    void refillIsRejectedDuringARoundAndAllowedAfterIt() throws Exception {
        UUID player = createPlayer();
        setChips(player, 50);
        UUID round = dealRound(player, 50, SEED_PLAYER_TURN); // chips now 0, round in progress

        getPlayer(player)
                .andExpect(jsonPath("$.chips").value(0))
                .andExpect(jsonPath("$.canRefill").value(false));
        refill(player).andExpect(status().isConflict());

        act(player, round, "STAND", 0).andExpect(jsonPath("$.outcome").value("LOSS")); // 12 vs 18
        getPlayer(player).andExpect(jsonPath("$.canRefill").value(true));

        refill(player)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.chips").value(1000))
                .andExpect(jsonPath("$.canRefill").value(false));
        assertThat(jdbc.queryForObject("select refills from players where id = ?", Integer.class, player))
                .isEqualTo(1);
    }
}
