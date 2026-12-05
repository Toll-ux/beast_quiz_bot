package best_quizbot.domain;

import java.time.LocalDateTime;

/**
 * Доменная модель сессии администратора.
 *
 * @param token уникальный токен сессии, выдаётся при успешном login
 * @param userId внутренний id юзера (users.id), которому принадлежит сессия
 * @param expiresAt момент, после которого сессия считается истёкшей
 */
public record AdminSession(String token, long userId, LocalDateTime expiresAt) {

    public AdminSession(String token, long userId, LocalDateTime expiresAt) {
        if (token == null || token.isBlank())
            throw new IllegalArgumentException("Token must not be blank");
        if (userId <= 0)
            throw new IllegalArgumentException("UserId must be a positive number");
        if (expiresAt == null)
            throw new IllegalArgumentException("ExpiresAt must not be null");

        this.token = token;
        this.userId = userId;
        this.expiresAt = expiresAt;
    }

    /**Проверяет, истекла ли сессия на момент времени now*/
    public boolean isExpired(LocalDateTime now) {
        return !expiresAt.isAfter(now);
    }
}
