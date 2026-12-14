package com.adrian.blackjack.api;

import com.adrian.blackjack.engine.Action;
import com.adrian.blackjack.engine.Card;
import com.adrian.blackjack.engine.Hand;
import com.adrian.blackjack.engine.Round;
import com.adrian.blackjack.engine.RoundStatus;
import com.adrian.blackjack.round.RoundEntity;
import java.util.List;
import org.springframework.stereotype.Component;

/**
 * The only place that decides what the client sees. Before the round is SETTLED the dealer shows the
 * upcard and a {"hidden": true} placeholder, and the dealer value counts the upcard only.
 * The seed is never mapped.
 */
@Component
public class RoundMapper {

    /**
     * @param chips the player's chips after this request, used for the DTO and to drop DOUBLE when the
     *              remaining chips can't cover a second bet
     */
    public RoundDto toDto(RoundEntity entity, Round round, int chips) {
        boolean settled = round.status() == RoundStatus.SETTLED;

        List<HandDto> playerHands = round.playerHands().stream()
                .map(hand -> new HandDto(cards(hand.cards()), hand.value(), hand.isSoft()))
                .toList();

        DealerDto dealer = settled
                ? new DealerDto(cards(round.dealerHand().cards()), round.dealerHand().value())
                : new DealerDto(
                        List.of(CardDto.of(round.dealerUpcard()), CardDto.HIDDEN),
                        Hand.of(round.dealerUpcard()).value());

        List<Action> allowedActions = round.allowedActions().stream()
                .filter(action -> action != Action.DOUBLE || chips >= round.bet())
                .toList();

        return new RoundDto(
                entity.getId(),
                round.status(),
                entity.getVersion(),
                round.bet(),
                round.stake(),
                playerHands,
                dealer,
                allowedActions,
                round.outcome().orElse(null),
                settled ? round.payout().getAsInt() : null,
                chips);
    }

    private static List<CardDto> cards(List<Card> cards) {
        return cards.stream().map(CardDto::of).toList();
    }
}
