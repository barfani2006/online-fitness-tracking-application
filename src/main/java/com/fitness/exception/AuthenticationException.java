package com.fitness.exception;

/**
 * Exception thrown for authentication or authorization failures.
 */
public class AuthenticationException extends AppException {

    public AuthenticationException(String message) {
        super(message, 401);
    }

    public AuthenticationException(String message, int statusCode) {
        super(message, statusCode);
    }
}
