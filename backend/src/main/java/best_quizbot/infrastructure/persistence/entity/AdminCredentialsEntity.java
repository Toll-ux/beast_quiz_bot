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
     * @param user юзер-админ, которому принадлежат эти credentials — обязателен, не просто
     *             его id: @MapsId выводит первичный ключ из этой ассоциации при persist,
     *             без неё Hibernate не может сгенерировать id (IdentifierGenerationException)
     * @param passwordHash хеш пароля, либо null — "пароль ещё не задан"
     * @throws IllegalArgumentException если user == null, либо у него ещё нет id (не persisted)
     */
    public AdminCredentialsEntity(UserEntity user, String passwordHash) {
        if (user == null)
            throw new IllegalArgumentException("user must not be null");
        if (user.getId() == null)
            throw new IllegalArgumentException("user must already be persisted (have an id)");

        this.user = user;
        this.userId = user.getId();
        this.passwordHash = passwordHash;
    }

    public Long getUserId() {
        return userId;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    /**
     * Устанавливает хеш пароля администратора. null не допущен здесь специально: "пароль не
     * задан" — это начальное состояние, выставляемое только триггером при INSERT (см. schema.sql),
     * а не что-то, что можно установить повторно через этот сеттер.
     *
     * @param passwordHash готовый хеш пароля, не сырой текст
     * @throws IllegalArgumentException если passwordHash == null, либо пустой/из пробелов
     */
    public void setPasswordHash(String passwordHash) {
        if (passwordHash == null || passwordHash.isBlank())
            throw new IllegalArgumentException("passwordHash must not be blank");

        this.passwordHash = passwordHash;
    }

}
