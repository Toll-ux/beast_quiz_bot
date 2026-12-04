package best_quizbot.domain;

/**
 * Represents the credentials of an admin user.
 */
public class AdminCredentials {
    /// The Telegram ID of the admin user.
    private final long telegramId;
    /// The hashed password of the admin user.
    private final String passwordHash;

    /**
     * Constructs an AdminCredentials object with the specified Telegram ID and password hash.
     *
     * @param telegramId   The Telegram ID of the admin user.
     * @param passwordHash The hashed password of the admin user.
     * @throws IllegalArgumentException if the Telegram ID is not positive or if the password hash is null or empty.
     */
    public AdminCredentials(long telegramId, String passwordHash) throws IllegalArgumentException {
        if (telegramId <= 0) {
            throw new IllegalArgumentException("Telegram ID must be a positive number.");
        }
        if (passwordHash == null || passwordHash.trim().isEmpty()) {
            throw new IllegalArgumentException("Password hash cannot be null or empty.");
        }
        this.telegramId = telegramId;
        this.passwordHash = passwordHash;
    }

    public long getTelegramId() {
        return telegramId;
    }

    public String getPasswordHash() {
        return passwordHash;
    }
}
