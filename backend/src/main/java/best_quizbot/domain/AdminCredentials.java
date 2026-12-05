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
     * @param passwordHash The hashed password of the admin user.
     * @throws IllegalArgumentException if the user id is not positive or if the password hash is null or empty.
     */
    public AdminCredentials(long userId, String passwordHash) throws IllegalArgumentException {
        if (userId <= 0) {
            throw new IllegalArgumentException("User id must be a positive number.");
        }
        if (passwordHash == null || passwordHash.trim().isEmpty()) {
            throw new IllegalArgumentException("Password hash cannot be null or empty.");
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
