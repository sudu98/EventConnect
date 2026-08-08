package com.project.eventconnect.modules.auth.entity;

import com.project.eventconnect.modules.user.entity.User;
import com.project.eventconnect.shared.entity.BaseEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * A single-use password reset grant.
 *
 * Only the SHA-256 hash of the token is stored — the raw value exists just once,
 * in the email we send. A dump of this table therefore cannot be replayed to
 * take over an account.
 */
@Getter
@Setter
@Entity
@Table(name = "password_reset_tokens")
@NoArgsConstructor
public class PasswordResetToken extends BaseEntity {

    @Column(name = "token_hash", nullable = false, unique = true, length = 64)
    private String tokenHash;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(name = "expires_at", nullable = false)
    private LocalDateTime expiresAt;

    /** Set the moment the token is redeemed, which is what makes it single-use. */
    @Column(name = "used_at")
    private LocalDateTime usedAt;

    public boolean isRedeemable(LocalDateTime now) {
        return usedAt == null && expiresAt.isAfter(now);
    }
}
