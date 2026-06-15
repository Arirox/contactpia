package com.contactpia.auth;

import com.contactpia.auth.dto.AuthResponse;
import com.contactpia.auth.dto.LoginRequest;
import com.contactpia.auth.dto.RefreshRequest;
import com.contactpia.auth.dto.SignupRequest;
import com.contactpia.auth.dto.UserResponse;
import com.contactpia.common.exception.AccountLockedException;
import com.contactpia.common.exception.EmailAlreadyExistsException;
import com.contactpia.security.JwtService;
import com.contactpia.security.LoginAttemptService;
import com.contactpia.security.RefreshTokenService;
import com.contactpia.user.Role;
import com.contactpia.user.User;
import com.contactpia.user.UserRepository;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final RefreshTokenService refreshTokenService;
    private final LoginAttemptService loginAttemptService;

    public AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder,
                       JwtService jwtService, RefreshTokenService refreshTokenService,
                       LoginAttemptService loginAttemptService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.refreshTokenService = refreshTokenService;
        this.loginAttemptService = loginAttemptService;
    }

    @Transactional
    public AuthResponse signup(SignupRequest request) {
        String email = request.email().trim().toLowerCase();
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new EmailAlreadyExistsException("Email is already registered");
        }
        User user = new User();
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setDisplayName(request.displayName().trim());
        user.setRole(Role.USER);
        user = userRepository.save(user);
        return issueTokens(user);
    }

    @Transactional
    public AuthResponse login(LoginRequest request) {
        String email = request.email().trim().toLowerCase();
        if (loginAttemptService.isLocked(email)) {
            throw new AccountLockedException(
                    "Account temporarily locked due to too many failed login attempts");
        }
        User user = userRepository.findByEmailIgnoreCase(email).orElse(null);
        if (user == null || !passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            long attempts = loginAttemptService.recordFailure(email);
            if (attempts >= loginAttemptService.getMaxAttempts()) {
                throw new AccountLockedException(
                        "Account temporarily locked due to too many failed login attempts");
            }
            throw new BadCredentialsException("Invalid email or password");
        }
        if (!user.isEnabled()) {
            throw new AccountLockedException("Account is disabled");
        }
        loginAttemptService.reset(email);
        return issueTokens(user);
    }

    @Transactional(readOnly = true)
    public AuthResponse refresh(RefreshRequest request) {
        Claims claims;
        try {
            claims = jwtService.parseRefreshToken(request.refreshToken());
        } catch (JwtException | IllegalArgumentException ex) {
            throw new BadCredentialsException("Invalid refresh token");
        }
        UUID userId = jwtService.getUserId(claims);
        String jti = claims.getId();
        if (jti == null || !refreshTokenService.isValid(jti, userId)) {
            throw new BadCredentialsException("Refresh token has been revoked");
        }
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new BadCredentialsException("Invalid refresh token"));
        // Rotate: revoke the used token and issue a fresh pair.
        refreshTokenService.revoke(jti);
        return issueTokens(user);
    }

    public void logout(RefreshRequest request) {
        try {
            Claims claims = jwtService.parseRefreshToken(request.refreshToken());
            if (claims.getId() != null) {
                refreshTokenService.revoke(claims.getId());
            }
        } catch (JwtException | IllegalArgumentException ignored) {
            // Already invalid; nothing to revoke.
        }
    }

    @Transactional(readOnly = true)
    public UserResponse currentUser(UUID userId) {
        return userRepository.findById(userId)
                .map(UserResponse::from)
                .orElseThrow(() -> new BadCredentialsException("User not found"));
    }

    private AuthResponse issueTokens(User user) {
        String accessToken = jwtService.generateAccessToken(user);
        String jti = UUID.randomUUID().toString();
        String refreshToken = jwtService.generateRefreshToken(user, jti);
        refreshTokenService.store(jti, user.getId());
        return AuthResponse.of(accessToken, refreshToken,
                jwtService.getAccessTtlSeconds(), UserResponse.from(user));
    }
}
