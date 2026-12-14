package com.adrian.blackjack.round;

import com.adrian.blackjack.engine.Outcome;
import com.adrian.blackjack.engine.RoundStatus;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface RoundRepository extends JpaRepository<RoundEntity, UUID> {

    /** Ownership check: a round that belongs to another player is simply not found. */
    Optional<RoundEntity> findByIdAndPlayerId(UUID id, UUID playerId);

    Optional<RoundEntity> findByPlayerIdAndStatus(UUID playerId, RoundStatus status);

    boolean existsByPlayerIdAndStatus(UUID playerId, RoundStatus status);

    interface OutcomeCount {
        Outcome getOutcome();

        long getCount();
    }

    @Query("""
            select r.outcome as outcome, count(r) as count
            from RoundEntity r
            where r.playerId = :playerId and r.status = :status
            group by r.outcome""")
    List<OutcomeCount> countOutcomes(UUID playerId, RoundStatus status);
}
