package com.contactpia.security;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * JWT configuration. Access and refresh tokens use separate secrets so a leaked
 * access secret cannot be used to mint refresh tokens.
 */
@ConfigurationProperties(prefix = "contactpia.jwt")
public class JwtProperties {

    /** HMAC secret for access tokens (must be >= 256 bits / 32 chars). */
    private String accessSecret;
    /** HMAC secret for refresh tokens (must be >= 256 bits / 32 chars). */
    private String refreshSecret;
    /** Access token lifetime in seconds. */
    private long accessTtlSeconds = 900;          // 15 min
    /** Refresh token lifetime in seconds. */
    private long refreshTtlSeconds = 1209600;     // 14 days
    private String issuer = "contactpia";

    public String getAccessSecret() {
        return accessSecret;
    }

    public void setAccessSecret(String accessSecret) {
        this.accessSecret = accessSecret;
    }

    public String getRefreshSecret() {
        return refreshSecret;
    }

    public void setRefreshSecret(String refreshSecret) {
        this.refreshSecret = refreshSecret;
    }

    public long getAccessTtlSeconds() {
        return accessTtlSeconds;
    }

    public void setAccessTtlSeconds(long accessTtlSeconds) {
        this.accessTtlSeconds = accessTtlSeconds;
    }

    public long getRefreshTtlSeconds() {
        return refreshTtlSeconds;
    }

    public void setRefreshTtlSeconds(long refreshTtlSeconds) {
        this.refreshTtlSeconds = refreshTtlSeconds;
    }

    public String getIssuer() {
        return issuer;
    }

    public void setIssuer(String issuer) {
        this.issuer = issuer;
    }
}
