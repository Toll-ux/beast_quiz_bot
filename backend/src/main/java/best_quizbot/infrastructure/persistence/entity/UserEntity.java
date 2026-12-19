package best_quizbot.infrastructure.persistence.entity;

import best_quizbot.domain.UserPermissions;
import best_quizbot.infrastructure.persistence.converter.LocalDateTimeStringConverter;
import jakarta.persistence.*;
import org.hibernate.annotations.Check;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Check(name = "users_role_allowed",
        constraints = "role IN ('ADMIN', 'NORMAL_PLAYER')")
@Check(name = "users_total_score_nonnegative",
        constraints = "total_score >= 0")
@Check(name = "users_is_real_boolean",
        constraints = "is_user_real IN (0, 1)")
@Check(name = "users_real_telegram_id_consistency",
        constraints = "((is_user_real = 1 AND telegram_id IS NOT NULL AND telegram_id > 0) " +
                "OR (is_user_real = 0 AND telegram_id IS NULL))")
@Table(name = "users")
public class UserEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false, columnDefinition = "integer")
    private Long id;

    /// Уникальность не объявлена здесь - она частичная (только среди archived_at IS NULL)
    /// и обеспечивается индексом uq_users_telegram_id_active в schema.sql
    @Column(name = "telegram_id", columnDefinition = "integer")
    private Long telegramId;

    @Column(name = "username")
    private String username = "";

    @Column(name = "nickname")
    private String nickname = "";

    @Enumerated(EnumType.STRING)
    @Column(name = "role", nullable = false)
    private UserPermissions permissions = UserPermissions.NORMAL_PLAYER;

    @Column(name = "total_score", nullable = false)
    private Integer totalScore = 0;

    @Column(name = "is_user_real", nullable = false, columnDefinition = "integer")
    private Boolean isUserReal = true;

    @Column(name = "archived_at")
    @Convert(converter = LocalDateTimeStringConverter.class)
    private LocalDateTime archivedAt;

    @OneToMany(mappedBy = "user", cascade = CascadeType.REMOVE, orphanRemoval = true)
    private List<QuizSessionEntity> sessions = new ArrayList<>();

    protected UserEntity(){}

    public UserEntity(long telegramId) {
        this.telegramId = telegramId;
    }

    /**Конструктор для фейкового юзера — telegramId может быть null, поэтому принимает boxed-тип
     * без автоанбоксинга в примитив.*/
    public UserEntity(Long telegramId) {
        this.telegramId = telegramId;
    }

    // Getters

    public Long getId() {
        return id;
    }

    public Long getTelegram_id() {
        return telegramId;
    }

    public String getUsername() {
        return username;
    }

    public String getNickname() {
        return nickname;
    }

    public Integer getTotalScore() {
        return totalScore;
    }

    public UserPermissions getPermissions() {
        return permissions;
    }

    public boolean isUserReal(){
        return isUserReal;
    }

// Setters

    /** Устанавливает новый username пользователя
     *
     * @param username - username на установку
     * @throws IllegalArgumentException если username == null;
     *                                  если username НЕ начинается с "@"
     */
    public void setUsername(String username) {
        if (username == null)
            throw new IllegalArgumentException("Username must not be null");
        if (!username.startsWith("@"))
            throw new IllegalArgumentException("Username must start with @");
        this.username = username;
    }

    /** Устанавливает новый nickname пользователя
     *
     * @param nickname - nickname на установку
     * @throws IllegalArgumentException если nickname пустой или равен null
     */
    public void setNickname(String nickname) {
        if (nickname == null || nickname.isBlank())
            throw new IllegalArgumentException("Nickname must not be Blank");
        this.nickname = nickname;
    }

    /** Прибавляет значение к полю totalScore
     *
     * @param score - на сколько нужно увеличить totalScore
     * @throws IllegalArgumentException если score < 0
     */
    public void updateTotalScore(int score) {
        if (score < 0) {
            throw new IllegalArgumentException("Score cannot be negative");
        }

        this.totalScore += score;
    }

    /** Устанавливает новый счет пользователю
     *
     * @param totalScore - счет на установку
     * @throws IllegalArgumentException если totalScore < 0;
     *                                  если новый totalScore меньше имеющегося
     */
    public void setTotalScore(int totalScore) {
        if (totalScore < 0)
            throw new IllegalArgumentException("Score cannot be negative");
        if (totalScore < this.totalScore)
            throw new IllegalArgumentException("New score cannot be less than the old one");

        this.totalScore = totalScore;
    }

    /** Устаналвливает права пользователя
     *
     * @param permissions - статус прав, который нужно установить
     * @throws IllegalArgumentException если permissions == null
     */
    public void setPermissions(UserPermissions permissions) {
        if (permissions == null)
            throw new IllegalArgumentException("Permissions must not be null");

        this.permissions = permissions;
    }

    /** Устанавливает Пользователю статус реального/нереального
     *
     * @param userReal - статус на установку (true - реальный, false - нереальный)
     */
    public void setUserReal(boolean userReal){
        isUserReal = userReal;
    }

    /**
     * Помечает пользователя архивным: строка остаётся в БД вместе со своей историей
     * (quiz_sessions и т.д.), но перестаёт быть "активной" - telegram_id освобождается
     * для переиспользования (см. uq_users_telegram_id_active в schema.sql).
     * Повторный вызов ничего не меняет.
     */
    public void archive(LocalDateTime now) {
        if (now == null)
            throw new IllegalArgumentException("Archive time must not be null");
        if (archivedAt == null)
            this.archivedAt = now;
    }

    public boolean isArchived() {
        return archivedAt != null;
    }

    public LocalDateTime getArchivedAt() {
        return archivedAt;
    }

    /**
     * Снимает признак архивации. Для неархивного пользователя вызов ничего не меняет.
     */
    public void restore() {
        this.archivedAt = null;
    }

    /**Функция делает юзера админом. Без проверок
     * @throws IllegalStateException если уже ADMIN
     */
    public void becomeAdmin(){
        if (permissions == UserPermissions.ADMIN)
            throw new IllegalStateException("User already admin");

        permissions = UserPermissions.ADMIN;
    }

    /**Функция делает юзера обычным пользователем
     * @throws IllegalStateException если уже NORMAL_PLAYER
     */
    public void becomeNormalUser(){
        if (permissions == UserPermissions.NORMAL_PLAYER)
            throw new IllegalStateException("User already normal user");

        permissions = UserPermissions.NORMAL_PLAYER;
    }
}
