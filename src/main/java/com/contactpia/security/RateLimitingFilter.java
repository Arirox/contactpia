package com.contactpia.security;

import com.contactpia.common.exception.ApiError;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.lang.NonNull;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Duration;

/**
 * Fixed-window, IP-based rate limiter for unauthenticated auth endpoints
 * (login/signup/refresh). Backed by Redis so the limit holds across instances.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 10)
public class RateLimitingFilter extends OncePerRequestFilter {

    private static final String KEY_PREFIX = "ratelimit:";

    private final StringRedisTemplate redis;
    private final ObjectMapper objectMapper;
    private final int maxRequests;
    private final Duration window;

    public RateLimitingFilter(StringRedisTemplate redis, ObjectMapper objectMapper,
                              @Value("${contactpia.security.rate-limit.max-requests:20}") int maxRequests,
                              @Value("${contactpia.security.rate-limit.window-seconds:60}") long windowSeconds) {
        this.redis = redis;
        this.objectMapper = objectMapper;
        this.maxRequests = maxRequests;
        this.window = Duration.ofSeconds(windowSeconds);
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String uri = request.getRequestURI();
        return !(uri.startsWith("/api/v1/auth/login")
                || uri.startsWith("/api/v1/auth/signup")
                || uri.startsWith("/api/v1/auth/refresh"));
    }

    @Override
    protected void doFilterInternal(@NonNull HttpServletRequest request,
                                    @NonNull HttpServletResponse response,
                                    @NonNull FilterChain filterChain)
            throws ServletException, IOException {
        String key = KEY_PREFIX + clientIp(request) + ":" + request.getRequestURI();
        Long count = redis.opsForValue().increment(key);
        if (count != null && count == 1L) {
            redis.expire(key, window);
        }
        if (count != null && count > maxRequests) {
            writeTooManyRequests(request, response);
            return;
        }
        filterChain.doFilter(request, response);
    }

    private void writeTooManyRequests(HttpServletRequest request, HttpServletResponse response)
            throws IOException {
        response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        ApiError error = ApiError.of(HttpStatus.TOO_MANY_REQUESTS.value(),
                "Too Many Requests", "Rate limit exceeded. Please try again later.",
                request.getRequestURI());
        objectMapper.writeValue(response.getWriter(), error);
    }

    private String clientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}
