package com.adrian.blackjack.api;

import org.springframework.http.HttpStatus;

/** An expected client error with a message that is safe to show (it never contains cards). */
public class ApiException extends RuntimeException {

    private final HttpStatus status;

    private ApiException(HttpStatus status, String message) {
        super(message);
        this.status = status;
    }

    public HttpStatus status() {
        return status;
    }

    public static ApiException playerNotFound() {
        return new ApiException(HttpStatus.NOT_FOUND, "Player not found.");
    }

    public static ApiException roundNotFound() {
        return new ApiException(HttpStatus.NOT_FOUND, "Round not found.");
    }

    public static ApiException conflict(String message) {
        return new ApiException(HttpStatus.CONFLICT, message);
    }

    public static ApiException insufficientChips(String message) {
        return new ApiException(HttpStatus.UNPROCESSABLE_CONTENT, message);
    }
}
