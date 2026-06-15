package com.contactpia.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;

/**
 * Tracks failed login attempts per email in Redis and signals when an account
 * should be locked, defending against password brute-forcing.
 */
@Service
public class LoginAttemptService {

    private static final String KEY_PREFIX = "loginattempts:";

    private final StringRedisTemplate redis;
    private final int maxAttempts;
    private final Duration lockoutDuration;

    public LoginAttemptService(StringRedisTemplate redis,
                               @Value("${contactpia.security.lockout.max-attempts:5}") int maxAttempts,
                               @Value("${contactpia.security.lockout.duration-seconds:900}") long lockoutSeconds) {
        this.redis = redis;
        this.maxAttempts = maxAttempts;
        this.lockoutDuration = Duration.ofSeconds(lockoutSeconds);
    }

    /** @return number of consecutive failures recorded so far (including this one). */
    public long recordFailure(String email) {
        String key = key(email);
        Long attempts = redis.opsForValue().increment(key);
        if (attempts != null && attempts == 1L) {
            redis.expire(key, lockoutDuration);
        }
        return attempts == null ? 0 : attempts;
    }

    public boolean isLocked(String email) {
        String value = redis.opsForValue().get(key(email));
        if (value == null) {
            return false;
        }
        try {
            return Long.parseLong(value) >= maxAttempts;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    public void reset(String email) {
        redis.delete(key(email));
    }

    public int getMaxAttempts() {
        return maxAttempts;
    }

    public Duration getLockoutDuration() {
        return lockoutDuration;
    }

    private String key(String email) {
        return KEY_PREFIX + email.toLowerCase();
    }
}
