package com.example.auth.security;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

/**
 * Repository for server-side refresh token state.
 */
public interface RefreshTokenRepository extends JpaRepository<RefreshToken, Long> {

    /**
     * Finds a token by its stored SHA-256 hash.
     *
     * @param tokenHash SHA-256 hash of the raw token value
     * @return matching token if found
     */
    Optional<RefreshToken> findByTokenHash(String tokenHash);

    /**
     * Returns all tokens in one rotation family.
     *
     * @param familyId refresh-token family id
     * @return token chain belonging to the same login session
     */
    List<RefreshToken> findAllByFamilyId(String familyId);
}
