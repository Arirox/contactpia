package com.contactpia.security;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.UUID;

/**
 * Tracks valid refresh tokens in Redis keyed by {@code jti}. Enables rotation
 * (old jti revoked when a new one is issued) and logout (jti revoked), preventing
 * refresh-token replay.
 */
@Service
public class RefreshTokenService {

    private static final String KEY_PREFIX = "refresh:";

    private final StringRedisTemplate redis;
    private final JwtService jwtService;

    public RefreshTokenService(StringRedisTemplate redis, JwtService jwtService) {
        this.redis = redis;
        this.jwtService = jwtService;
    }

    /** Persists a freshly issued refresh token's jti -> userId mapping with TTL. */
    public void store(String jti, UUID userId) {
        redis.opsForValue().set(key(jti), userId.toString(),
                Duration.ofSeconds(jwtService.getRefreshTtlSeconds()));
    }

    public boolean isValid(String jti, UUID userId) {
        String stored = redis.opsForValue().get(key(jti));
        return stored != null && stored.equals(userId.toString());
    }

    public void revoke(String jti) {
        redis.delete(key(jti));
    }

    private String key(String jti) {
        return KEY_PREFIX + jti;
    }
}
