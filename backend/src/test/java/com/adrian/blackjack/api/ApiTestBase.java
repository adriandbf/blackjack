package com.adrian.blackjack.api;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import com.adrian.blackjack.round.SeedSource;
import com.jayway.jsonpath.JsonPath;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.testcontainers.postgresql.PostgreSQLContainer;

/**
 * Full stack against real Postgres (Flyway V1, partial unique index, SELECT … FOR UPDATE).
 * Seeds are fixed so the cards are known (same seeds as the engine's ReplayTest):
 * seed 2 deals player 2D KD vs dealer 5H (hole 7C), then the shoe continues 3C 3S 3S QC;
 * seed 11 deals player 6S 2H vs dealer 4H (hole 8D), then 10D KC.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(ApiTestBase.Config.class)
abstract class ApiTestBase {

    static final long SEED_PLAYER_TURN = 2L;
    static final long SEED_DOUBLE_WINS = 11L;

    @TestConfiguration(proxyBeanMethods = false)
    static class Config {

        @Bean
        @ServiceConnection
        PostgreSQLContainer postgres() {
            return new PostgreSQLContainer("postgres:16-alpine");
        }

        @Bean
        @Primary
        FixedSeeds fixedSeeds() {
            return new FixedSeeds();
        }
    }

    static class FixedSeeds implements SeedSource {
        private final Deque<Long> seeds = new ArrayDeque<>();

        void set(long... next) {
            seeds.clear();
            for (long seed : next) {
                seeds.add(seed);
            }
        }

        @Override
        public long nextSeed() {
            if (seeds.isEmpty()) {
                throw new IllegalStateException("Test did not set a seed");
            }
            return seeds.poll();
        }
    }

    @Autowired
    MockMvc mvc;

    @Autowired
    FixedSeeds seeds;

    @Autowired
    JdbcTemplate jdbc;

    @BeforeEach
    void clearSeeds() {
        seeds.set();
    }

    UUID createPlayer() throws Exception {
        String body = mvc.perform(post("/players")).andReturn().getResponse().getContentAsString();
        return UUID.fromString(JsonPath.read(body, "$.id"));
    }

    ResultActions deal(UUID playerId, int bet) throws Exception {
        return mvc.perform(post("/players/{id}/rounds", playerId)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"bet\": " + bet + "}"));
    }

    UUID dealRound(UUID playerId, int bet, long seed) throws Exception {
        seeds.set(seed);
        String body = deal(playerId, bet).andReturn().getResponse().getContentAsString();
        return UUID.fromString(JsonPath.read(body, "$.id"));
    }

    ResultActions act(UUID playerId, UUID roundId, String action, int expectedVersion) throws Exception {
        return mvc.perform(post("/players/{id}/rounds/{roundId}/actions", playerId, roundId)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"action\": \"" + action + "\", \"expectedVersion\": " + expectedVersion + "}"));
    }

    ResultActions activeRound(UUID playerId) throws Exception {
        return mvc.perform(get("/players/{id}/rounds/active", playerId));
    }

    ResultActions getPlayer(UUID playerId) throws Exception {
        return mvc.perform(get("/players/{id}", playerId));
    }

    ResultActions refill(UUID playerId) throws Exception {
        return mvc.perform(post("/players/{id}/refill", playerId));
    }

    void setChips(UUID playerId, int chips) {
        jdbc.update("update players set chips = ? where id = ?", chips, playerId);
    }
}
