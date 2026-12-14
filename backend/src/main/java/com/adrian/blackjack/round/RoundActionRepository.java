package com.adrian.blackjack.round;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RoundActionRepository extends JpaRepository<RoundActionEntity, RoundActionId> {

    List<RoundActionEntity> findByRoundIdOrderBySeqAsc(UUID roundId);
}
