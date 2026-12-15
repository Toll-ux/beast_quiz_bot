package best_quizbot.domain;

/**
 * Represents the credentials of an admin user.
 */
public class AdminCredentials {
    /// Внутренний id юзера в БД (users.id), на который ссылается admin_credentials.user_id. Не telegram_id.
    private final long userId;
    /// The hashed password of the admin user.
    private final String passwordHash;

    /**
     * Constructs an AdminCredentials object with the specified internal user id and password hash.
     *
     * @param userId   Внутренний id юзера (users.id), а не его Telegram ID.
     * @param passwordHash Хеш пароля, или null — это валидное промежуточное состояние
     *                     "пароль ещё не задан" (сразу после promoteToAdmin).
     * @throws IllegalArgumentException если userId не положительный, либо passwordHash —
     *         пустая/состоящая из пробелов строка (а не null).
     */
    public AdminCredentials(long userId, String passwordHash) throws IllegalArgumentException {
        if (userId <= 0) {
            throw new IllegalArgumentException("User id must be a positive number.");
        }
        if (passwordHash != null && passwordHash.trim().isEmpty()) {
            throw new IllegalArgumentException("Password hash must not be blank (use null for \"not set yet\").");
        }
        this.userId = userId;
        this.passwordHash = passwordHash;
    }

    public long getUserId() {
        return userId;
    }

    public String getPasswordHash() {
        return passwordHash;
    }
}
