package com.example.auth.security;

/**
 * Thrown when an already-rotated refresh token is presented again.
 * <p>
 * Reuse strongly suggests token theft or replay, so the whole token family is
 * revoked when this happens.
 */
public class RefreshTokenReuseException extends RuntimeException {

    /**
     * @param message human-readable failure reason
     */
    public RefreshTokenReuseException(String message) {
        super(message);
    }
}
