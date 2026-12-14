package com.adrian.blackjack.engine;

/** Thrown when an action is not in {@link Round#allowedActions()}. */
public final class IllegalActionException extends RuntimeException {

    public IllegalActionException(String message) {
        super(message);
    }
}
