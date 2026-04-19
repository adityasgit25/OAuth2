package com.example.auth.security;

import com.example.auth.user.AppUser;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;
import java.util.UUID;

/**
 * Manages server-side refresh tokens and rotation.
 * <p>
 * Rotation means every successful refresh invalidates the previous refresh token
 * and issues a new one. If an old token is ever seen again, the whole token
 * family is revoked because that suggests replay.
 */
@Service
public class RefreshTokenService {

    private final RefreshTokenRepository refreshTokenRepository;
    private final long refreshTokenExpirationSeconds;

    public RefreshTokenService(
            RefreshTokenRepository refreshTokenRepository,
            @Value("${app.refresh-token.expiration-seconds}") long refreshTokenExpirationSeconds
    ) {
        this.refreshTokenRepository = refreshTokenRepository;
        this.refreshTokenExpirationSeconds = refreshTokenExpirationSeconds;
    }

    /**
     * Creates a brand-new refresh-token family for a newly authenticated user.
     *
     * @param user authenticated application user
     * @param request request used to capture basic client metadata
     * @return raw refresh token value plus the owning user
     */
    @Transactional
    public IssuedRefreshToken issueToken(AppUser user, HttpServletRequest request) {
        String familyId = UUID.randomUUID().toString();
        return persistToken(user, familyId, request);
    }

    /**
     * Rotates an existing refresh token.
     * <p>
     * If the current token is active, it is revoked and a replacement token in
     * the same family is created. If the current token was already revoked, the
     * full family is revoked because token replay is suspected.
     *
     * @param rawToken opaque refresh token from the browser cookie
     * @param request request used to capture basic client metadata
     * @return replacement raw refresh token plus the owning user
     */
    @Transactional
    public IssuedRefreshToken rotateToken(String rawToken, HttpServletRequest request) {
        RefreshToken currentToken = findActiveToken(rawToken);
        Instant now = Instant.now();

        if (currentToken.isRevoked()) {
            revokeFamily(currentToken.getFamilyId(), now);
            throw new RefreshTokenReuseException("Refresh token reuse detected; the session family was revoked.");
        }

        if (currentToken.isExpired(now)) {
            currentToken.setRevokedAt(now);
            refreshTokenRepository.save(currentToken);
            throw new InvalidRefreshTokenException("Refresh token expired.");
        }

        IssuedRefreshToken replacement = persistToken(currentToken.getUser(), currentToken.getFamilyId(), request);
        currentToken.setRevokedAt(now);
        currentToken.setReplacedByTokenId(replacement.tokenId());
        refreshTokenRepository.save(currentToken);
        return replacement;
    }

    /**
     * Revokes the current refresh token if it exists.
     *
     * @param rawToken opaque refresh token from the browser cookie
     */
    @Transactional
    public void revokeToken(String rawToken) {
        if (rawToken == null || rawToken.isBlank()) {
            return;
        }

        refreshTokenRepository.findByTokenHash(hashToken(rawToken)).ifPresent(token -> {
            if (!token.isRevoked()) {
                token.setRevokedAt(Instant.now());
                refreshTokenRepository.save(token);
            }
        });
    }

    private RefreshToken findActiveToken(String rawToken) {
        if (rawToken == null || rawToken.isBlank()) {
            throw new InvalidRefreshTokenException("Refresh token cookie is missing.");
        }

        return refreshTokenRepository.findByTokenHash(hashToken(rawToken))
                .orElseThrow(() -> new InvalidRefreshTokenException("Refresh token is unknown."));
    }

    private IssuedRefreshToken persistToken(AppUser user, String familyId, HttpServletRequest request) {
        Instant now = Instant.now();
        String rawToken = generateOpaqueToken();

        RefreshToken refreshToken = new RefreshToken();
        refreshToken.setTokenId(UUID.randomUUID().toString());
        refreshToken.setFamilyId(familyId);
        refreshToken.setTokenHash(hashToken(rawToken));
        refreshToken.setUser(user);
        refreshToken.setCreatedAt(now);
        refreshToken.setExpiresAt(now.plusSeconds(refreshTokenExpirationSeconds));
        refreshToken.setCreatedByIp(request.getRemoteAddr());
        refreshToken.setUserAgent(request.getHeader("User-Agent"));

        RefreshToken savedToken = refreshTokenRepository.save(refreshToken);
        return new IssuedRefreshToken(rawToken, savedToken.getUser(), savedToken.getTokenId());
    }

    private void revokeFamily(String familyId, Instant now) {
        List<RefreshToken> familyTokens = refreshTokenRepository.findAllByFamilyId(familyId);
        for (RefreshToken familyToken : familyTokens) {
            if (!familyToken.isRevoked()) {
                familyToken.setRevokedAt(now);
            }
        }
        refreshTokenRepository.saveAll(familyTokens);
    }

    private String generateOpaqueToken() {
        String value = UUID.randomUUID() + ":" + UUID.randomUUID();
        return Base64.getUrlEncoder().withoutPadding()
                .encodeToString(value.getBytes(StandardCharsets.UTF_8));
    }

    private String hashToken(String rawToken) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(rawToken.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 must be available in the JDK.", exception);
        }
    }

    /**
     * Return type used when the service mints a refresh token.
     *
     * @param rawToken raw token value that should be sent to the browser
     * @param user owning application user
     * @param tokenId new refresh token id recorded in the database
     */
    public record IssuedRefreshToken(String rawToken, AppUser user, String tokenId) {
    }
}
