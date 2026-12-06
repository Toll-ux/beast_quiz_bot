package best_quizbot.infrastructure.persistence.entity;

import jakarta.persistence.*;

/**
 * Сущность admin_credentials: хеш пароля администратора. user_id одновременно первичный
 * и внешний ключ на users.id (@MapsId — shared primary key), поэтому отдельного surrogate
 * id нет: строка существует 1:1 с юзером-админом, создаётся/удаляется триггерами в schema.sql.
 */
@Entity
@Table(name = "admin_credentials")
public class AdminCredentialsEntity {

    @Id
    @Column(name = "user_id", columnDefinition = "integer")
    private Long userId;


    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @MapsId
    @JoinColumn(name = "user_id", referencedColumnName = "id", columnDefinition = "integer")
    private UserEntity user;


    @Column(name = "password_hash", nullable = true, columnDefinition = "text")
    private String passwordHash;


    /// Required by JPA
    protected AdminCredentialsEntity() {}

    /**
     * @param userId внутренний id юзера (users.id), не telegram_id
     * @param passwordHash хеш пароля, либо null — "пароль ещё не задан"
     */
    public AdminCredentialsEntity(Long userId, String passwordHash) {
        this.userId = userId;
        this.passwordHash = passwordHash;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

}
