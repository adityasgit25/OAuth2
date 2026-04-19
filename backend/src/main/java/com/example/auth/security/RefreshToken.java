package com.example.auth.security;

import com.example.auth.user.AppUser;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.Instant;

/**
 * Persistent refresh token record stored on the server.
 * <p>
 * The browser only stores the opaque token value inside an HttpOnly cookie.
 * The server stores a hash of that token plus metadata used for rotation and
 * replay detection.
 */
@Entity
@Table(name = "refresh_token")
public class RefreshToken {

    /**
     * Database primary key.
     */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * Logical token id used to track replacement chains.
     */
    @Column(nullable = false, unique = true, length = 36)
    private String tokenId;

    /**
     * Groups a login session's rotated refresh tokens into one token family.
     */
    @Column(nullable = false, length = 36)
    private String familyId;

    /**
     * SHA-256 hash of the raw refresh token value.
     * <p>
     * Storing only the hash limits damage if the database is leaked.
     */
    @Column(nullable = false, unique = true, length = 64)
    private String tokenHash;

    /**
     * Owner of this refresh token.
     */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private AppUser user;

    /**
     * Time when this token becomes invalid even if it was never used.
     */
    @Column(nullable = false)
    private Instant expiresAt;

    /**
     * Time when this token was created.
     */
    @Column(nullable = false)
    private Instant createdAt;

    /**
     * Time when this token was revoked because it was rotated, logged out, or
     * the server detected replay.
     */
    private Instant revokedAt;

    /**
     * The next token id created when this token was rotated.
     */
    @Column(length = 36)
    private String replacedByTokenId;

    /**
     * Optional IP address captured when the token was minted.
     */
    private String createdByIp;

    /**
     * Optional user agent captured when the token was minted.
     */
    @Column(length = 512)
    private String userAgent;

    /**
     * @return database primary key
     */
    public Long getId() {
        return id;
    }

    /**
     * @param id database primary key
     */
    public void setId(Long id) {
        this.id = id;
    }

    /**
     * @return logical token id
     */
    public String getTokenId() {
        return tokenId;
    }

    /**
     * @param tokenId logical token id
     */
    public void setTokenId(String tokenId) {
        this.tokenId = tokenId;
    }

    /**
     * @return token family id shared across rotated tokens
     */
    public String getFamilyId() {
        return familyId;
    }

    /**
     * @param familyId token family id shared across rotated tokens
     */
    public void setFamilyId(String familyId) {
        this.familyId = familyId;
    }

    /**
     * @return stored SHA-256 token hash
     */
    public String getTokenHash() {
        return tokenHash;
    }

    /**
     * @param tokenHash stored SHA-256 token hash
     */
    public void setTokenHash(String tokenHash) {
        this.tokenHash = tokenHash;
    }

    /**
     * @return user who owns this token
     */
    public AppUser getUser() {
        return user;
    }

    /**
     * @param user user who owns this token
     */
    public void setUser(AppUser user) {
        this.user = user;
    }

    /**
     * @return token expiry timestamp
     */
    public Instant getExpiresAt() {
        return expiresAt;
    }

    /**
     * @param expiresAt token expiry timestamp
     */
    public void setExpiresAt(Instant expiresAt) {
        this.expiresAt = expiresAt;
    }

    /**
     * @return creation timestamp
     */
    public Instant getCreatedAt() {
        return createdAt;
    }

    /**
     * @param createdAt creation timestamp
     */
    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    /**
     * @return revocation timestamp, or null if still active
     */
    public Instant getRevokedAt() {
        return revokedAt;
    }

    /**
     * @param revokedAt revocation timestamp
     */
    public void setRevokedAt(Instant revokedAt) {
        this.revokedAt = revokedAt;
    }

    /**
     * @return replacement token id, or null if no rotation has happened yet
     */
    public String getReplacedByTokenId() {
        return replacedByTokenId;
    }

    /**
     * @param replacedByTokenId replacement token id
     */
    public void setReplacedByTokenId(String replacedByTokenId) {
        this.replacedByTokenId = replacedByTokenId;
    }

    /**
     * @return source IP recorded at creation time
     */
    public String getCreatedByIp() {
        return createdByIp;
    }

    /**
     * @param createdByIp source IP recorded at creation time
     */
    public void setCreatedByIp(String createdByIp) {
        this.createdByIp = createdByIp;
    }

    /**
     * @return browser user agent recorded at creation time
     */
    public String getUserAgent() {
        return userAgent;
    }

    /**
     * @param userAgent browser user agent recorded at creation time
     */
    public void setUserAgent(String userAgent) {
        this.userAgent = userAgent;
    }

    /**
     * @return true if the token has been explicitly revoked
     */
    public boolean isRevoked() {
        return revokedAt != null;
    }

    /**
     * @param now point in time used for evaluation
     * @return true if the token is already past its expiry time
     */
    public boolean isExpired(Instant now) {
        return expiresAt.isBefore(now);
    }
}
