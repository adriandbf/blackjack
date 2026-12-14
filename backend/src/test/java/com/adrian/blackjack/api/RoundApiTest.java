package com.adrian.blackjack.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

class RoundApiTest extends ApiTestBase {

    @Test
    void fullRoundHitThenStand() throws Exception {
        UUID player = createPlayer();
        seeds.set(SEED_PLAYER_TURN);

        String dealt = deal(player, 50)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PLAYER_TURN"))
                .andExpect(jsonPath("$.version").value(0))
                .andExpect(jsonPath("$.bet").value(50))
                .andExpect(jsonPath("$.stake").value(50))
                .andExpect(jsonPath("$.chips").value(950))
                .andExpect(jsonPath("$.playerHands[0].value").value(12))
                .andExpect(jsonPath("$.allowedActions", contains("HIT", "STAND", "DOUBLE")))
                .andExpect(jsonPath("$.outcome").isEmpty())
                .andExpect(jsonPath("$.payout").isEmpty())
                .andReturn().getResponse().getContentAsString();
        UUID round = UUID.fromString(JsonPath.read(dealt, "$.id"));

        act(player, round, "HIT", 0)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.version").value(1))
                .andExpect(jsonPath("$.playerHands[0].cards[2].rank").value("3"))
                .andExpect(jsonPath("$.playerHands[0].value").value(15))
                .andExpect(jsonPath("$.allowedActions", contains("HIT", "STAND")));

        act(player, round, "STAND", 1)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SETTLED"))
                .andExpect(jsonPath("$.version").value(2))
                .andExpect(jsonPath("$.outcome").value("LOSS"))
                .andExpect(jsonPath("$.payout").value(0))
                .andExpect(jsonPath("$.dealer.cards.length()").value(4))
                .andExpect(jsonPath("$.dealer.value").value(18))
                .andExpect(jsonPath("$.allowedActions").isEmpty())
                .andExpect(jsonPath("$.chips").value(950));

        activeRound(player).andExpect(status().isNoContent());
        getPlayer(player)
                .andExpect(jsonPath("$.chips").value(950))
                .andExpect(jsonPath("$.stats.handsPlayed").value(1))
                .andExpect(jsonPath("$.stats.losses").value(1));
    }

    @Test
    void fullRoundDoubleTakesSecondBetAndPaysOnTheStake() throws Exception {
        UUID player = createPlayer();
        UUID round = dealRound(player, 50, SEED_DOUBLE_WINS);

        act(player, round, "DOUBLE", 0)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SETTLED"))
                .andExpect(jsonPath("$.outcome").value("DEALER_BUST"))
                .andExpect(jsonPath("$.bet").value(50))
                .andExpect(jsonPath("$.stake").value(100))
                .andExpect(jsonPath("$.payout").value(200))
                .andExpect(jsonPath("$.chips").value(1100)); // 1000 - 50 - 50 + 200

        getPlayer(player)
                .andExpect(jsonPath("$.chips").value(1100))
                .andExpect(jsonPath("$.stats.wins").value(1));
    }

    @Test
    void staleExpectedVersionIsRejectedAndChangesNothing() throws Exception {
        UUID player = createPlayer();
        UUID round = dealRound(player, 50, SEED_PLAYER_TURN);
        act(player, round, "HIT", 0).andExpect(status().isOk());

        // A second tab still holding version 0.
        act(player, round, "STAND", 0)
                .andExpect(status().isConflict())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));

        activeRound(player)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PLAYER_TURN"))
                .andExpect(jsonPath("$.version").value(1))
                .andExpect(jsonPath("$.playerHands[0].cards.length()").value(3));
    }

    @Test
    void holeCardIsHiddenUntilSettled() throws Exception {
        UUID player = createPlayer();
        seeds.set(SEED_PLAYER_TURN);
        String fromDeal = deal(player, 50).andReturn().getResponse().getContentAsString();
        String fromResume = activeRound(player).andReturn().getResponse().getContentAsString();

        for (String body : new String[] {fromDeal, fromResume}) {
            Map<String, Object> upcard = JsonPath.read(body, "$.dealer.cards[0]");
            Map<String, Object> hole = JsonPath.read(body, "$.dealer.cards[1]");
            int dealerCards = JsonPath.read(body, "$.dealer.cards.length()");
            int dealerValue = JsonPath.read(body, "$.dealer.value");

            assertThat(dealerCards).isEqualTo(2);
            assertThat(upcard).containsExactlyInAnyOrderEntriesOf(Map.of("rank", "5", "suit", "H"));
            assertThat(hole).containsExactlyEntriesOf(Map.of("hidden", true)); // no rank, no suit
            assertThat(dealerValue).isEqualTo(5); // upcard only
            assertThat(body).doesNotContain("\"rank\":\"7\",\"suit\":\"C\"").doesNotContain("seed");
        }
    }

    @Test
    void roundOfAnotherPlayerIsNotFound() throws Exception {
        UUID owner = createPlayer();
        UUID other = createPlayer();
        UUID round = dealRound(owner, 50, SEED_PLAYER_TURN);

        act(other, round, "HIT", 0).andExpect(status().isNotFound());

        activeRound(owner)
                .andExpect(jsonPath("$.version").value(0))
                .andExpect(jsonPath("$.playerHands[0].cards.length()").value(2));
    }
}
