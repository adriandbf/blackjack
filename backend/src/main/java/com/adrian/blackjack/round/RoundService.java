package com.adrian.blackjack.round;

import com.adrian.blackjack.api.ApiException;
import com.adrian.blackjack.api.RoundDto;
import com.adrian.blackjack.api.RoundMapper;
import com.adrian.blackjack.engine.Action;
import com.adrian.blackjack.engine.IllegalActionException;
import com.adrian.blackjack.engine.Round;
import com.adrian.blackjack.engine.RoundStatus;
import com.adrian.blackjack.engine.Shoe;
import com.adrian.blackjack.player.Player;
import com.adrian.blackjack.player.PlayerRepository;
import jakarta.persistence.EntityManager;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Round lifecycle. Chips and round state change in one transaction, always locking the player row
 * before touching the round.
 * <p>
 * Logging rule: never log an engine {@code Round} or {@code Hand}, or {@code dealerHand()}; log ids,
 * status and outcome only. The hole card must not reach the logs before the round is settled.
 */
@Service
public class RoundService {

    private static final Logger log = LoggerFactory.getLogger(RoundService.class);

    private final PlayerRepository players;
    private final RoundRepository rounds;
    private final RoundActionRepository actions;
    private final SeedSource seeds;
    private final RoundMapper mapper;
    private final EntityManager em;

    public RoundService(PlayerRepository players, RoundRepository rounds, RoundActionRepository actions,
                        SeedSource seeds, RoundMapper mapper, EntityManager em) {
        this.players = players;
        this.rounds = rounds;
        this.actions = actions;
        this.seeds = seeds;
        this.mapper = mapper;
        this.em = em;
    }

    /** Takes the bet and deals. The round may already be SETTLED (a natural on either side). */
    @Transactional
    public RoundDto deal(UUID playerId, int bet) {
        Player player = lockPlayer(playerId);
        if (rounds.existsByPlayerIdAndStatus(playerId, RoundStatus.PLAYER_TURN)) {
            throw ApiException.conflict("A round is already in progress.");
        }
        if (player.getChips() < bet) {
            throw ApiException.insufficientChips("Not enough chips for a bet of " + bet + ".");
        }

        long seed = seeds.nextSeed();
        Round round = Round.deal(Shoe.shuffled(seed), bet);
        RoundEntity entity = new RoundEntity(UUID.randomUUID(), playerId, bet, seed, Round.RULES_VERSION);
        player.takeChips(bet);
        settleIfOver(entity, round, player);
        em.persist(entity);
        rounds.flush(); // via the repository proxy, so DB errors are translated (race -> 409, not 500)

        log.info("Round {} dealt for player {}: status={} outcome={}",
                entity.getId(), playerId, entity.getStatus(), entity.getOutcome());
        return mapper.toDto(entity, round, player.getChips());
    }

    /** Applies one player action. See PLAN.md "Consistency / double-submit protection". */
    @Transactional
    public RoundDto act(UUID playerId, UUID roundId, Action action, int expectedVersion) {
        Player player = lockPlayer(playerId);
        RoundEntity entity = rounds.findByIdAndPlayerId(roundId, playerId)
                .orElseThrow(ApiException::roundNotFound);
        if (entity.getVersion() != expectedVersion) {
            throw ApiException.conflict("This round has changed since you loaded it. Reload and try again.");
        }
        if (entity.getStatus() == RoundStatus.SETTLED) {
            throw ApiException.conflict("This round is already over.");
        }

        List<RoundActionEntity> history = actions.findByRoundIdOrderBySeqAsc(roundId);
        Round round = replay(entity, history);

        // DOUBLE that the rules allow but the chips don't cover: 422. A DOUBLE the rules forbid falls through to 409.
        if (action == Action.DOUBLE && round.allowedActions().contains(Action.DOUBLE)
                && player.getChips() < entity.getBet()) {
            throw ApiException.insufficientChips("Not enough chips to double.");
        }

        int stakeBefore = round.stake();
        round.apply(action); // IllegalActionException -> 409
        em.persist(new RoundActionEntity(roundId, (short) history.size(), action));
        player.takeChips(round.stake() - stakeBefore); // the second bet on a DOUBLE, otherwise 0
        settleIfOver(entity, round, player);
        entity.touch();
        rounds.flush(); // bumps @Version now (response carries it); translated errors like deal()

        log.info("Round {} action {}: status={} outcome={}", roundId, action, entity.getStatus(), entity.getOutcome());
        return mapper.toDto(entity, round, player.getChips());
    }

    /** The player's in-progress round, for resuming after a refresh. */
    @Transactional(readOnly = true)
    public Optional<RoundDto> active(UUID playerId) {
        Player player = players.findById(playerId).orElseThrow(ApiException::playerNotFound);
        return rounds.findByPlayerIdAndStatus(playerId, RoundStatus.PLAYER_TURN)
                .map(entity -> mapper.toDto(
                        entity,
                        replay(entity, actions.findByRoundIdOrderBySeqAsc(entity.getId())),
                        player.getChips()));
    }

    private Player lockPlayer(UUID playerId) {
        return players.findByIdForUpdate(playerId).orElseThrow(ApiException::playerNotFound);
    }

    /**
     * Rebuilds the engine round from seed + stored actions. Any disagreement with the stored row means
     * corrupt or incompatible data: IllegalStateException, which the handler turns into a 500.
     */
    private Round replay(RoundEntity entity, List<RoundActionEntity> history) {
        if (entity.getRulesVersion() != Round.RULES_VERSION) {
            throw new IllegalStateException("Round " + entity.getId() + " uses rules version "
                    + entity.getRulesVersion() + " but this server replays version " + Round.RULES_VERSION);
        }
        Round round;
        try {
            round = Round.replay(entity.getSeed(), entity.getBet(),
                    history.stream().map(RoundActionEntity::getAction).toList());
        } catch (IllegalActionException e) {
            throw new IllegalStateException("Stored actions of round " + entity.getId() + " cannot be replayed", e);
        }
        if (round.status() != entity.getStatus()) {
            throw new IllegalStateException("Replay of round " + entity.getId() + " gives status " + round.status()
                    + " but the stored status is " + entity.getStatus());
        }
        return round;
    }

    private static void settleIfOver(RoundEntity entity, Round round, Player player) {
        if (round.status() == RoundStatus.SETTLED) {
            int payout = round.payout().orElseThrow();
            entity.settle(round.outcome().orElseThrow(), payout);
            player.addChips(payout);
        }
    }
}
