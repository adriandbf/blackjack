package com.adrian.blackjack.engine;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;

/** One round of single-hand blackjack against the dealer. */
public final class Round {

    /** Bump whenever a rule change could change the result of replaying a stored round. */
    public static final short RULES_VERSION = 1;

    // Templates only: allowedActions() hands out copies, never these instances.
    private static final EnumSet<Action> OPENING_ACTIONS = EnumSet.of(Action.HIT, Action.STAND, Action.DOUBLE);
    private static final EnumSet<Action> LATER_ACTIONS = EnumSet.of(Action.HIT, Action.STAND);
    private static final EnumSet<Action> NO_ACTIONS = EnumSet.noneOf(Action.class);

    private final Shoe shoe;
    private final int bet;
    private final List<Action> actions = new ArrayList<>();

    private int stake;
    private Hand player;
    private Hand dealer;
    private RoundStatus status = RoundStatus.PLAYER_TURN;
    private Outcome outcome;

    private Round(Shoe shoe, int bet) {
        this.shoe = shoe;
        this.bet = bet;
        this.stake = bet;
    }

    /**
     * Deals player, dealer upcard, player, dealer hole card; then peeks and settles naturals.
     *
     * @throws IllegalArgumentException if bet is not positive
     */
    public static Round deal(Shoe shoe, int bet) {
        Objects.requireNonNull(shoe, "shoe");
        if (bet <= 0) {
            throw new IllegalArgumentException("bet must be positive: " + bet);
        }
        Round round = new Round(shoe, bet);
        Card player1 = shoe.draw();
        Card upcard = shoe.draw();
        Card player2 = shoe.draw();
        Card hole = shoe.draw();
        round.player = Hand.of(player1, player2);
        round.dealer = Hand.of(upcard, hole);
        round.settleNaturals();
        return round;
    }

    /** deal(Shoe.shuffled(seed), bet), then applies each action in order. */
    public static Round replay(long seed, int bet, List<Action> actions) {
        Objects.requireNonNull(actions, "actions");
        Round round = deal(Shoe.shuffled(seed), bet);
        for (Action action : actions) {
            round.apply(action);
        }
        return round;
    }

    /**
     * @throws NullPointerException     if action is null
     * @throws IllegalActionException   if action is not allowed now (state is left unchanged)
     */
    public void apply(Action action) {
        Objects.requireNonNull(action, "action");
        if (!allowedActions().contains(action)) {
            throw new IllegalActionException(action + " is not allowed when " + status
                    + " (allowed: " + allowedActions() + ")");
        }
        // Draw before recording anything, so a failed player draw leaves the round unchanged.
        switch (action) {
            case HIT -> {
                Card card = shoe.draw();
                actions.add(action);
                player = player.with(card);
                if (player.isBust()) {
                    settle(Outcome.PLAYER_BUST);
                } else if (player.value() == 21) {
                    finishWithDealer();
                }
            }
            case STAND -> {
                actions.add(action);
                finishWithDealer();
            }
            case DOUBLE -> {
                Card card = shoe.draw();
                actions.add(action);
                stake = bet * 2;
                player = player.with(card);
                if (player.isBust()) {
                    settle(Outcome.PLAYER_BUST);
                } else {
                    finishWithDealer();
                }
            }
        }
    }

    private void settleNaturals() {
        boolean playerNatural = player.isBlackjack();
        boolean dealerNatural = dealer.isBlackjack(); // the peek
        if (playerNatural && dealerNatural) {
            settle(Outcome.PUSH);
        } else if (playerNatural) {
            settle(Outcome.PLAYER_BLACKJACK);
        } else if (dealerNatural) {
            settle(Outcome.DEALER_BLACKJACK);
        }
    }

    private void finishWithDealer() {
        while (DealerPolicy.shouldHit(dealer)) {
            dealer = dealer.with(shoe.draw());
        }
        if (dealer.isBust()) {
            settle(Outcome.DEALER_BUST);
        } else if (player.value() > dealer.value()) {
            settle(Outcome.WIN);
        } else if (player.value() < dealer.value()) {
            settle(Outcome.LOSS);
        } else {
            settle(Outcome.PUSH);
        }
    }

    private void settle(Outcome result) {
        outcome = result;
        status = RoundStatus.SETTLED;
    }

    public RoundStatus status() {
        return status;
    }

    /**
     * Rule-legal actions only; DOUBLE only on the first decision; empty when SETTLED.
     * <p>
     * Always a fresh {@link EnumSet}, empty case included, so callers can use
     * {@code EnumSet.copyOf} on it safely. Changing the copy doesn't affect the round.
     */
    public Set<Action> allowedActions() {
        if (status == RoundStatus.SETTLED) {
            return NO_ACTIONS.clone();
        }
        return actions.isEmpty() ? OPENING_ACTIONS.clone() : LATER_ACTIONS.clone();
    }

    /** Always exactly one hand for now. */
    public List<Hand> playerHands() {
        return List.of(player);
    }

    /** The FULL dealer hand, hole card included; the API mapper hides the hole card. */
    public Hand dealerHand() {
        return dealer;
    }

    public Card dealerUpcard() {
        return dealer.cards().get(0);
    }

    /** The original bet. */
    public int bet() {
        return bet;
    }

    /** The bet, or 2 × bet after DOUBLE. */
    public int stake() {
        return stake;
    }

    /** Player actions applied, in order (not the dealer's automatic draws). */
    public List<Action> actions() {
        return List.copyOf(actions);
    }

    public Optional<Outcome> outcome() {
        return Optional.ofNullable(outcome);
    }

    public OptionalInt payout() {
        return outcome == null ? OptionalInt.empty() : OptionalInt.of(Payout.chipsReturned(outcome, stake));
    }
}