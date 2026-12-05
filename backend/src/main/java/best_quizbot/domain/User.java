package best_quizbot.domain;

/**Domain - Юзер*/
public class User {
    /**Идентификатор тг: 10 значное число или меньше, уникальное для любого пользователя и бота
     * может быть null если юзер не реальный*/
    public final Long telegramId;
    /**Имя пользователя (имя с @)
     *  может быть null*/
    private String username;
    /**Ник пользователя (без @)
     * Может быть null*/
    private String nickname;
    /**Счет за все партии*/
    private int totalScore;
    /**Статус пользователя*/
    private UserPermissions permissions;
    /**Флаг, указывающий, является ли пользователь реальным (не ботом)*/
    private final boolean isUserReal;

    /** Перегруженный конструктор создает объект и проверяет корректность telegramId и id.
     * Можно на этих полях или на всех
     *
     * @throws IllegalArgumentException если telegramId = null и юзер реальный
     * @throws IllegalArgumentException если telegramId, или счет неверные
     * @throws NullPointerException если username или nickname null
     */
    public User(Long telegramId) {
        this(telegramId, "", "", 0);
    }


    public User(Long telegramId, String username, String nickname, int totalScore) {
        this(telegramId, username, nickname, totalScore, true);
    }

    public User(Long telegramId, String username, String nickname, int totalScore, boolean isUserReal) {
        if (isUserReal && telegramId == null) throw new IllegalArgumentException("Telegram id must not be null for real user");
        if (!isUserReal && telegramId != null) throw new IllegalArgumentException("Telegram id must be null for fake user");
        if (isUserReal && telegramId <= 0) throw new IllegalArgumentException("Telegram id must be positive for real user");
        if (totalScore < 0)
            throw new IllegalArgumentException("Score cannot be negative");
        if (username == null) throw new IllegalArgumentException("Username must not be null");
        if (nickname == null) throw new IllegalArgumentException("Nickname must not be null");

        this.telegramId = telegramId;
        this.username = username;
        this.nickname = nickname;
        this.totalScore = totalScore;
        this.permissions = UserPermissions.NORMAL_PLAYER;
        this.isUserReal = isUserReal;
    }

    public User(User other) {
        this.telegramId = other.telegramId;
        this.username = other.username;
        this.nickname = other.nickname;
        this.totalScore = other.totalScore;
        this.permissions = other.permissions;
        this.isUserReal = other.isUserReal;
    }

    public String getUsername() {
        return username;
    }

    public String getNickname() {
        return nickname;
    }

    public int getTotalScore() {
        return totalScore;
    }

    public void setUsername(String username) {
        if (username == null || username.isBlank())
            throw new IllegalArgumentException("Username must not be Blank");

        if (!username.startsWith("@"))
            throw new IllegalArgumentException("Username must start with @");

        this.username = username;
    }

    public void setNickname(String nickname) {
        if (nickname == null || nickname.isBlank())
            throw new IllegalArgumentException("Nickname must not be Blank");

        this.nickname = nickname;
    }

    public void updateTotalScore(int score) {
        if (score < 0) {
            throw new IllegalArgumentException("Score cannot be negative");
        }

        this.totalScore = this.totalScore + score;
    }

    /**Функция делает юзера админом. Без проверок
     * @throws IllegalStateException если уже админ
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

    public boolean isUserAdmin(){
        return permissions == UserPermissions.ADMIN;
    }

    public boolean isUserNormalPlayer(){
        return permissions == UserPermissions.NORMAL_PLAYER;
    }

    public boolean isUserReal() {
        return isUserReal;
    }
}