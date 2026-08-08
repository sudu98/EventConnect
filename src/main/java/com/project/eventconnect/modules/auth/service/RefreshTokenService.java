package com.project.eventconnect.modules.auth.service;

import com.project.eventconnect.modules.auth.entity.RefreshToken;
import com.project.eventconnect.modules.auth.exception.InvalidCredentialsException;
import com.project.eventconnect.modules.auth.repository.RefreshTokenRepository;
import com.project.eventconnect.modules.user.entity.User;
import com.project.eventconnect.modules.user.enums.UserStatus;
import com.project.eventconnect.shared.security.SecureTokens;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
@Slf4j
public class RefreshTokenService {

    private final RefreshTokenRepository refreshTokenRepository;

    @Value("${app.security.refresh-token.expiration-ms}")
    private long expirationMs;

    /** Mints a new refresh token and returns the raw value — the only time it exists in plaintext. */
    @Transactional
    public String issue(User user) {
        String rawToken = SecureTokens.generate();

        RefreshToken token = new RefreshToken();
        token.setUser(user);
        token.setTokenHash(SecureTokens.hash(rawToken));
        token.setExpiresAt(LocalDateTime.now().plusNanos(expirationMs * 1_000_000));
        refreshTokenRepository.save(token);

        log.info("Refresh token issued for userId: {}", user.getId());
        return rawToken;
    }

    /**
     * Redeems a refresh token, revoking it in the process. The caller is expected
     * to immediately {@link #issue} a replacement — that rotation is what limits
     * the damage of a leaked token to a single use.
     */
    @Transactional
    public User redeem(String rawToken) {
        if (rawToken == null || rawToken.isBlank()) {
            throw new InvalidCredentialsException("Refresh token is required");
        }

        RefreshToken token = refreshTokenRepository.findByTokenHash(SecureTokens.hash(rawToken))
                .orElseThrow(() -> {
                    log.warn("Refresh attempted with an unrecognised token");
                    return new InvalidCredentialsException("Invalid or expired refresh token");
                });

        if (!token.isActive(LocalDateTime.now())) {
            log.warn("Refresh attempted with a revoked or expired token for userId: {}",
                    token.getUser().getId());
            throw new InvalidCredentialsException("Invalid or expired refresh token");
        }

        User user = token.getUser();
        if (user.getStatus() != UserStatus.ACTIVE) {
            log.warn("Refresh rejected — userId {} is {}", user.getId(), user.getStatus());
            throw new InvalidCredentialsException("Invalid or expired refresh token");
        }

        token.setRevokedAt(LocalDateTime.now());
        refreshTokenRepository.save(token);

        return user;
    }

    /** Best-effort sign-out: an unknown token is not an error worth reporting. */
    @Transactional
    public void revoke(String rawToken) {
        if (rawToken == null || rawToken.isBlank()) {
            return;
        }
        refreshTokenRepository.findByTokenHash(SecureTokens.hash(rawToken))
                .filter(token -> token.getRevokedAt() == null)
                .ifPresent(token -> {
                    token.setRevokedAt(LocalDateTime.now());
                    refreshTokenRepository.save(token);
                    log.info("Refresh token revoked for userId: {}", token.getUser().getId());
                });
    }

    /** Called after a password change so existing sessions cannot outlive it. */
    @Transactional
    public int revokeAllForUser(Long userId) {
        int revoked = refreshTokenRepository.revokeAllForUser(userId, LocalDateTime.now());
        if (revoked > 0) {
            log.info("Revoked {} refresh tokens for userId: {}", revoked, userId);
        }
        return revoked;
    }

    @Transactional
    public int purgeExpiredTokens() {
        return refreshTokenRepository.deleteExpiredBefore(LocalDateTime.now());
    }
}
