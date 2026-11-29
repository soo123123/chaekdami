package com.chaekdami.user.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Duration;
import java.time.LocalDateTime;

@Entity
@Table(name = "refresh_tokens", indexes = {
        @Index(name = "idx_refresh_tokens_user_id", columnList = "user_id")
})
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class RefreshToken {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(name = "token_hash", nullable = false, unique = true, length = 64)
    private String tokenHash;

    @Column(name = "expires_at", nullable = false)
    private LocalDateTime expiresAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "revoked_at")
    private LocalDateTime revokedAt;

    /** 이 토큰을 교체할 때 내준 토큰. 새 토큰이 먼저 지워질 수 있어 외래 키를 걸지 않는다. */
    @Column(name = "replaced_by_id")
    private Long replacedById;

    /** 재발급 응답이 끊겨 교체된 뒤 다시 온 것을 한 번 허용한 시각. */
    @Column(name = "grace_used_at")
    private LocalDateTime graceUsedAt;

    public RefreshToken(User user, String tokenHash, LocalDateTime expiresAt) {
        this.user = user;
        this.tokenHash = tokenHash;
        this.expiresAt = expiresAt;
    }

    @PrePersist
    public void prePersist() {
        this.createdAt = LocalDateTime.now();
    }

    public void revoke(LocalDateTime revokedAt) {
        if (this.revokedAt == null) {
            this.revokedAt = revokedAt;
        }
    }

    /** 재발급으로 교체한다. 회전과 허용 재발급 모두 이번에 내준 토큰을 가리키게 한다. */
    public void replaceWith(Long newTokenId, LocalDateTime now) {
        revoke(now);
        this.replacedById = newTokenId;
    }

    /**
     * 교체된 지 {@code window} 안이고 아직 허용을 쓰지 않았으면 다시 와도 도난으로 보지 않는다.
     * 교체할 때 내준 토큰이 아직 쓰이지 않았는지는 호출한 쪽에서 확인한다.
     */
    public boolean canUseGrace(LocalDateTime now, Duration window) {
        return revokedAt != null
                && graceUsedAt == null
                && replacedById != null
                && revokedAt.plus(window).isAfter(now)
                && !isExpired(now);
    }

    public void useGrace(Long newTokenId, LocalDateTime now) {
        this.graceUsedAt = now;
        this.replacedById = newTokenId;
    }

    public boolean isRevoked() {
        return revokedAt != null;
    }

    public boolean isExpired(LocalDateTime now) {
        return !expiresAt.isAfter(now);
    }
}
