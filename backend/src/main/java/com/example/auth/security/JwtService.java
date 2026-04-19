package com.example.auth.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.time.Instant;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Encapsulates JWT creation and verification.
 * <p>
 * The app creates its own JWT after Google login succeeds, then stores that
 * token in an HttpOnly cookie for future API requests.
 */
@Service
public class JwtService {

    private final SecretKey signingKey;
    private final long jwtExpirationSeconds;

    public JwtService(
            @Value("${app.jwt.secret}") String secret,
            @Value("${app.jwt.expiration-seconds}") long jwtExpirationSeconds
    ) {
        // The configured secret is stored as Base64 text and decoded before use.
        this.signingKey = Keys.hmacShaKeyFor(Decoders.BASE64.decode(secret));
        this.jwtExpirationSeconds = jwtExpirationSeconds;
    }

    /**
     * Creates a signed JWT containing the user data needed on later requests.
     *
     * @param principal authenticated application user
     * @return compact JWT string
     */
    public String generateToken(AppUserPrincipal principal) {
        Instant now = Instant.now();
        Map<String, Object> claims = new HashMap<>();
        claims.put("uid", principal.id());
        claims.put("email", principal.email());
        claims.put("name", principal.name());
        claims.put("picture", principal.pictureUrl());
        claims.put("roles", principal.roles());

        return Jwts.builder()
                .claims(claims)
                .subject(principal.email())
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plusSeconds(jwtExpirationSeconds)))
                .signWith(signingKey)
                .compact();
    }

    /**
     * Validates the token signature and returns its claims payload.
     *
     * @param token signed JWT string
     * @return parsed claims
     */
    public Claims parseClaims(String token) {
        return Jwts.parser()
                .verifyWith(signingKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    /**
     * Converts token claims into the app's principal object.
     *
     * @param token signed JWT string
     * @return principal reconstructed from token claims
     */
    public AppUserPrincipal toPrincipal(String token) {
        Claims claims = parseClaims(token);
        @SuppressWarnings("unchecked")
        List<String> roles = claims.get("roles", List.class);
        return new AppUserPrincipal(
                claims.get("uid", Long.class),
                claims.get("email", String.class),
                claims.get("name", String.class),
                claims.get("picture", String.class),
                Set.copyOf(roles)
        );
    }
}
