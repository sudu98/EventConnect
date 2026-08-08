package com.project.eventconnect.modules.auth.service;

import com.project.eventconnect.modules.auth.entity.PasswordResetToken;
import com.project.eventconnect.modules.auth.exception.AuthValidationException;
import com.project.eventconnect.modules.auth.repository.PasswordResetTokenRepository;
import com.project.eventconnect.modules.user.entity.User;
import com.project.eventconnect.modules.user.enums.UserStatus;
import com.project.eventconnect.modules.user.repository.UserRepository;
import com.project.eventconnect.shared.email.EmailService;
import com.project.eventconnect.shared.email.EmailTemplateService;
import com.project.eventconnect.shared.security.SecureTokens;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Locale;

/**
 * Password reset by emailed single-use link.
 *
 * Both entry points are deliberately silent about whether an account exists:
 * {@link #requestReset} always succeeds, so the endpoint cannot be used to
 * enumerate registered email addresses.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class ForgotPasswordService {

    private final UserRepository userRepository;
    private final PasswordResetTokenRepository tokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final EmailService emailService;
    private final EmailTemplateService emailTemplateService;
    private final RefreshTokenService refreshTokenService;

    @Value("${app.security.password-reset.expiration-ms}")
    private long expirationMs;

    @Value("${app.frontend.base-url}")
    private String frontendBaseUrl;

    @Transactional
    public void requestReset(String rawEmail) {
        String email = normalizeEmail(rawEmail);

        userRepository.findByEmailIgnoreCaseAndStatus(email, UserStatus.ACTIVE)
                .ifPresentOrElse(
                        this::issueToken,
                        () -> log.info("Password reset requested for unknown or inactive email: {}", email));
    }

    @Transactional
    public void resetPassword(String rawToken, String newPassword) {
        if (rawToken == null || rawToken.isBlank()) {
            throw new AuthValidationException("Reset token is required");
        }

        PasswordResetToken token = tokenRepository.findByTokenHash(SecureTokens.hash(rawToken))
                .orElseThrow(() -> {
                    log.warn("Password reset attempted with an unrecognised token");
                    return new AuthValidationException("This reset link is invalid or has already been used");
                });

        if (!token.isRedeemable(LocalDateTime.now())) {
            log.warn("Password reset attempted with a spent or expired token for userId: {}",
                    token.getUser().getId());
            throw new AuthValidationException("This reset link has expired. Please request a new one.");
        }

        User user = token.getUser();
        user.setPassword(passwordEncoder.encode(newPassword));
        userRepository.save(user);

        token.setUsedAt(LocalDateTime.now());
        tokenRepository.save(token);

        // Whoever knew the old password should not keep a live session — that is
        // the whole point of resetting after a suspected compromise.
        refreshTokenService.revokeAllForUser(user.getId());

        log.info("Password reset completed for userId: {}", user.getId());
    }

    /**
     * Housekeeping for rows nobody will ever redeem. Safe to call from a
     * scheduled job; returns how many were removed.
     */
    @Transactional
    public int purgeExpiredTokens() {
        int removed = tokenRepository.deleteExpiredBefore(LocalDateTime.now());
        if (removed > 0) {
            log.info("Purged {} expired password reset tokens", removed);
        }
        return removed;
    }

    private void issueToken(User user) {
        // A fresh request supersedes any link still sitting in the inbox.
        tokenRepository.deleteUnusedByUserId(user.getId());

        String rawToken = SecureTokens.generate();

        PasswordResetToken token = new PasswordResetToken();
        token.setUser(user);
        token.setTokenHash(SecureTokens.hash(rawToken));
        token.setExpiresAt(LocalDateTime.now().plusNanos(expirationMs * 1_000_000));
        tokenRepository.save(token);

        sendResetEmail(user, rawToken);
        log.info("Password reset token issued for userId: {}", user.getId());
    }

    private void sendResetEmail(User user, String rawToken) {
        String resetLink = frontendBaseUrl + "/reset-password?token=" + rawToken;
        long expiryMinutes = expirationMs / 60_000;

        try {
            String html = emailTemplateService.buildPasswordResetEmail(
                    user.getFirstName(), resetLink, expiryMinutes);
            emailService.sendHtmlEmail(user.getEmail(), "Reset your EventConnect password", html);
        } catch (Exception ex) {
            // The token is already committed; surfacing SMTP trouble to the caller
            // would both leak that the account exists and help nobody.
            log.error("Failed to send password reset email to userId: {}", user.getId(), ex);
        }
    }

    private String normalizeEmail(String email) {
        if (email == null || email.trim().isEmpty()) {
            throw new AuthValidationException("Email cannot be null or blank");
        }
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
