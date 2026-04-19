package com.example.auth.security;

/**
 * Thrown when a refresh token is missing, expired, unknown, or otherwise invalid.
 */
public class InvalidRefreshTokenException extends RuntimeException {

    /**
     * @param message human-readable failure reason
     */
    public InvalidRefreshTokenException(String message) {
        super(message);
    }
}
