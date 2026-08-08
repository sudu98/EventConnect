package com.project.eventconnect.modules.auth.entity;

import com.project.eventconnect.modules.user.entity.User;
import com.project.eventconnect.shared.entity.BaseEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * Long-lived credential that buys a fresh access token without re-entering a
 * password. Rotated on every use: redeeming one revokes it and issues a
 * replacement, so a stolen token is usable at most once.
 */
@Getter
@Setter
@Entity
@Table(name = "refresh_tokens")
@NoArgsConstructor
public class RefreshToken extends BaseEntity {

    @Column(name = "token_hash", nullable = false, unique = true, length = 64)
    private String tokenHash;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(name = "expires_at", nullable = false)
    private LocalDateTime expiresAt;

    @Column(name = "revoked_at")
    private LocalDateTime revokedAt;

    public boolean isActive(LocalDateTime now) {
        return revokedAt == null && expiresAt.isAfter(now);
    }
}
