package best_quizbot.infrastructure.persistence.entity;

import jakarta.persistence.*;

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

    public AdminCredentialsEntity(Long userId, UserEntity user, String passwordHash) {
        this.userId = userId;
        this.user = user;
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

    public UserEntity getUser() {
        return user;
    }

    public void setUser(UserEntity user) {
        this.user = user;
    }
}
