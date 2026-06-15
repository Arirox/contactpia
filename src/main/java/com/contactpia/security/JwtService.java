package com.contactpia.security;

import com.contactpia.user.User;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.UUID;

/**
 * Issues and parses signed JWTs. Access tokens carry the user role for stateless
 * authorization; refresh tokens carry a unique {@code jti} so they can be tracked
 * and revoked in Redis.
 */
@Service
public class JwtService {

    private static final String CLAIM_TYPE = "type";
    private static final String CLAIM_ROLE = "role";

    private final JwtProperties props;
    private final SecretKey accessKey;
    private final SecretKey refreshKey;

    public JwtService(JwtProperties props) {
        this.props = props;
        this.accessKey = Keys.hmacShaKeyFor(props.getAccessSecret().getBytes(StandardCharsets.UTF_8));
        this.refreshKey = Keys.hmacShaKeyFor(props.getRefreshSecret().getBytes(StandardCharsets.UTF_8));
    }

    public String generateAccessToken(User user) {
        Instant now = Instant.now();
        return Jwts.builder()
                .issuer(props.getIssuer())
                .subject(user.getId().toString())
                .claim(CLAIM_TYPE, TokenType.ACCESS.name())
                .claim(CLAIM_ROLE, user.getRole().name())
                .claim("email", user.getEmail())
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plusSeconds(props.getAccessTtlSeconds())))
                .signWith(accessKey)
                .compact();
    }

    /**
     * @return the generated refresh token; the supplied {@code jti} lets callers
     * persist/revoke it.
     */
    public String generateRefreshToken(User user, String jti) {
        Instant now = Instant.now();
        return Jwts.builder()
                .issuer(props.getIssuer())
                .subject(user.getId().toString())
                .id(jti)
                .claim(CLAIM_TYPE, TokenType.REFRESH.name())
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plusSeconds(props.getRefreshTtlSeconds())))
                .signWith(refreshKey)
                .compact();
    }

    public Claims parseAccessToken(String token) {
        return parse(token, accessKey, TokenType.ACCESS);
    }

    public Claims parseRefreshToken(String token) {
        return parse(token, refreshKey, TokenType.REFRESH);
    }

    private Claims parse(String token, SecretKey key, TokenType expectedType) {
        Claims claims = Jwts.parser()
                .verifyWith(key)
                .requireIssuer(props.getIssuer())
                .build()
                .parseSignedClaims(token)
                .getPayload();
        if (!expectedType.name().equals(claims.get(CLAIM_TYPE, String.class))) {
            throw new io.jsonwebtoken.JwtException("Unexpected token type");
        }
        return claims;
    }

    public UUID getUserId(Claims claims) {
        return UUID.fromString(claims.getSubject());
    }

    public String getRole(Claims claims) {
        return claims.get(CLAIM_ROLE, String.class);
    }

    public long getAccessTtlSeconds() {
        return props.getAccessTtlSeconds();
    }

    public long getRefreshTtlSeconds() {
        return props.getRefreshTtlSeconds();
    }
}
