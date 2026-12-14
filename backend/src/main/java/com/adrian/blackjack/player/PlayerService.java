package com.adrian.blackjack.player;

import static com.adrian.blackjack.TableRules.MIN_BET;
import static com.adrian.blackjack.TableRules.STARTING_CHIPS;

import com.adrian.blackjack.api.ApiException;
import com.adrian.blackjack.api.PlayerDto;
import com.adrian.blackjack.api.StatsDto;
import com.adrian.blackjack.engine.RoundStatus;
import com.adrian.blackjack.round.RoundRepository;
import jakarta.persistence.EntityManager;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PlayerService {

    private final PlayerRepository players;
    private final RoundRepository rounds;
    private final EntityManager em;

    public PlayerService(PlayerRepository players, RoundRepository rounds, EntityManager em) {
        this.players = players;
        this.rounds = rounds;
        this.em = em;
    }

    @Transactional
    public PlayerDto create() {
        Player player = new Player(UUID.randomUUID(), STARTING_CHIPS);
        em.persist(player);
        return toDto(player);
    }

    @Transactional(readOnly = true)
    public PlayerDto get(UUID id) {
        return toDto(players.findById(id).orElseThrow(ApiException::playerNotFound));
    }

    /** Refill to 1,000, only when chips are below the minimum bet and no round is in progress. */
    @Transactional
    public PlayerDto refill(UUID id) {
        Player player = players.findByIdForUpdate(id).orElseThrow(ApiException::playerNotFound);
        if (hasActiveRound(id)) {
            throw ApiException.conflict("Finish the current round before refilling.");
        }
        if (player.getChips() >= MIN_BET) {
            throw ApiException.conflict("You can refill when you have fewer than " + MIN_BET + " chips.");
        }
        player.refillTo(STARTING_CHIPS);
        return toDto(player);
    }

    private boolean hasActiveRound(UUID playerId) {
        return rounds.existsByPlayerIdAndStatus(playerId, RoundStatus.PLAYER_TURN);
    }

    private PlayerDto toDto(Player player) {
        int wins = 0;
        int pushes = 0;
        int losses = 0;
        for (RoundRepository.OutcomeCount row : rounds.countOutcomes(player.getId(), RoundStatus.SETTLED)) {
            int n = (int) row.getCount();
            switch (row.getOutcome().result()) {
                case WIN -> wins += n;
                case PUSH -> pushes += n;
                case LOSS -> losses += n;
            }
        }
        boolean canRefill = player.getChips() < MIN_BET && !hasActiveRound(player.getId());
        return new PlayerDto(player.getId(), player.getChips(), canRefill,
                new StatsDto(wins + pushes + losses, wins, pushes, losses));
    }
}
