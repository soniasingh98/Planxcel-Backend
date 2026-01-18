package com.planxcel.planxcel.exceptions;

/**
 * Exception thrown when a task status transition is invalid
 */
public class InvalidTaskTransitionException extends RuntimeException {
    public InvalidTaskTransitionException(String message) {
        super(message);
    }

    public InvalidTaskTransitionException(String message, Throwable cause) {
        super(message, cause);
    }
}

