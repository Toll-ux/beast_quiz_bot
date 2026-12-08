package best_quizbot.infrastructure.persistence.entity;

import best_quizbot.infrastructure.persistence.converter.LocalDateTimeStringConverter;
import jakarta.persistence.*;

import java.time.LocalDateTime;

/**
 * Сущность admin_sessions: сессионный токен администратора со скользящим TTL (expiresAt
 * продлевается при каждом успешном authenticate — см. AdminAuthService). Удаляется при logout,
 * по истечении TTL, либо триггером при разжаловании юзера (см. schema.sql).
 */
@Entity
@Table(name = "admin_sessions")
public class AdminSessionEntity {

    @Id
    @Column(name = "token", nullable = false)
    private String token;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private UserEntity user;

    @Column(name = "expires_at", nullable = false)
    @Convert(converter = LocalDateTimeStringConverter.class)
    private LocalDateTime expiresAt;

    /// Required by JPA
    protected AdminSessionEntity() {}

    /**
     * @param token случайный токен сессии (UUID)
     * @param user юзер-админ, которому принадлежит сессия
     * @param expiresAt момент истечения сессии
     * @throws IllegalArgumentException если токен, юзер или expiresAt равны null или токен пустой
     */
    public AdminSessionEntity(String token, UserEntity user, LocalDateTime expiresAt) {
        if (token == null || token.isBlank())
            throw new IllegalArgumentException("Token must not be blank");
        if (user == null)
            throw new IllegalArgumentException("User must not be null");
        if (expiresAt == null)
            throw new IllegalArgumentException("ExpiresAt must not be null");

        this.token = token;
        this.user = user;
        this.expiresAt = expiresAt;
    }

    public String getToken() {
        return token;
    }

    public UserEntity getUser() {
        return user;
    }

    public LocalDateTime getExpiresAt() {
        return expiresAt;
    }

    /**
     * Устанавливает момент истечения срока действия сессии администратора.
     *
     * @param expiresAt новый момент истечения сессии
     * @throws IllegalArgumentException если expiresAt равен null
     */
    public void setExpiresAt(LocalDateTime expiresAt) {
        if (expiresAt == null)
            throw new IllegalArgumentException("ExpiresAt must not be null");
        this.expiresAt = expiresAt;
    }
}
