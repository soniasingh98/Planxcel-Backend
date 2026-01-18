package com.planxcel.planxcel.exceptions;

/**
 * Exception thrown when a user does not have permission to perform an action
 */
public class UnauthorizedException extends RuntimeException {
    public UnauthorizedException(String message) {
        super(message);
    }

    public UnauthorizedException(String message, Throwable cause) {
        super(message, cause);
    }
}

