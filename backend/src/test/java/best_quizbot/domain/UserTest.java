package best_quizbot.domain;


import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;


class UserTest {
    final long tgId =123333L;
    final String username = "@qwer";
    final String nickname = "alex123";
    final int totalScore = 123;
    final User uBaseReference = new User(tgId);
    final User uAddReference = new User(tgId, username, nickname, totalScore);

    @DisplayName("Перегруженный конструктор работает")
    @Test
    void ConstructorDefaultValues() {
        assertEquals(tgId, uBaseReference.telegramId);
        assertEquals("", uBaseReference.getNickname());
        assertEquals("", uBaseReference.getUsername());
        assertEquals(0, uBaseReference.getTotalScore());
        assertTrue(uBaseReference.isUserNormalPlayer());
    }

    @DisplayName("Конструктор работает")
    @Test
    void ConstructorSomeValues(){
        assertEquals(tgId, uAddReference.telegramId);
        assertEquals(username, uAddReference.getUsername());
        assertEquals(nickname, uAddReference.getNickname());
        assertEquals(totalScore, uAddReference.getTotalScore());
        assertTrue(uAddReference.isUserNormalPlayer());
    }


    @DisplayName("Конструктор инициализация телеграм id 0")
    @Test
    void ConstructorZeroTgId(){
        IllegalArgumentException thrown = assertThrows(IllegalArgumentException.class, () ->
                new User(0L));
        assertEquals("Telegram id must be positive for real user", thrown.getMessage());
    }


    @DisplayName("Конструктор инициализация телеграм id < 0")
    @Test
    void ConstructorNegativeTgId(){
        IllegalArgumentException thrown = assertThrows(IllegalArgumentException.class, () ->
            new User(-100L));

        assertEquals("Telegram id must be positive for real user", thrown.getMessage());
    }

    @DisplayName("Конструктор инициализация счет = 0")
    @Test
    void ConstructorZeroTotalScore(){
        assertDoesNotThrow(() -> new User(tgId, username, nickname, 0));
    }

    @DisplayName("Конструктор инициализация счет < 0")
    @Test
    void ConstructorNegativeTotalScore(){
        IllegalArgumentException thrown = assertThrows(IllegalArgumentException.class, () ->
            new User(tgId, username, nickname, -100));

        assertEquals("Score cannot be negative", thrown.getMessage());
    }

    @DisplayName("Конструктор инициализация nickname null")
    @Test
    void ConstructorNullNickname(){
        IllegalArgumentException thrown = assertThrows(IllegalArgumentException.class, () ->
                new User(tgId, username, null, totalScore));

        assertEquals("Nickname must not be null", thrown.getMessage());
    }

    @DisplayName("Конструктор инициализация username null")
    @Test
    void ConstructorNullUsername(){
        IllegalArgumentException thrown = assertThrows(IllegalArgumentException.class, () ->
                new User(tgId, null, nickname, totalScore));

        assertEquals("Username must not be null", thrown.getMessage());
    }

    @DisplayName("Обновить счет задан отрицательный счет")
    @Test
    void updateTotalScoreNegativeInput(){
        IllegalArgumentException baseConstructor = assertThrows(IllegalArgumentException.class, () -> uAddReference.updateTotalScore(-100));
        assertEquals("Score cannot be negative", baseConstructor.getMessage());

        IllegalArgumentException addedConstructor = assertThrows(IllegalArgumentException.class, () -> uBaseReference.updateTotalScore(-100));
        assertEquals("Score cannot be negative", addedConstructor.getMessage());
    }

    @DisplayName("Обновить счет, задан счет больше предыдущего")
    @Test
    void updateTotalScoreBiggerRes () {
        int totalScoreNew = 12;
        User user = new User(tgId);
        user.updateTotalScore(totalScoreNew);
        assertEquals(totalScoreNew, user.getTotalScore());
    }

    @DisplayName("Обновить счет, задан счет меньше предыдущего")
    @Test
    void updateTotalScoreLessRes () {
        int totalScoreNew = 12;
        User user = new User(tgId, username, nickname, totalScore);
        user.updateTotalScore(totalScoreNew);
        assertNotEquals(totalScoreNew, user.getTotalScore());
    }

    @DisplayName("Обновить счет, задан счет такой же")
    @Test
    void updateTotalScoreSameRes () {
        User user = new User(tgId, username, nickname, totalScore);
        user.updateTotalScore(10);
        assertEquals(totalScore + 10, user.getTotalScore());
    }

    @DisplayName("setUsername нормально работает")
    @Test
    void SetUsername() {
        User user = new User(tgId);
        user.setUsername(username);
        assertEquals(username, user.getUsername());
    }

    @DisplayName("setUsername получил пустую строчку")
    @Test
    void setEmptyUsername (){
        User user = new User( tgId);
        IllegalArgumentException thrown = assertThrows(IllegalArgumentException.class, () ->
            user.setUsername(""));

        assertEquals("Username must not be Blank", thrown.getMessage());
    }

    @DisplayName("setUsername получил null")
    @Test
    void setNullUsername (){
        User user = new User(tgId);
        IllegalArgumentException thrown = assertThrows(IllegalArgumentException.class, () ->
                user.setUsername(null));

        assertEquals("Username must not be Blank", thrown.getMessage());
    }

    @DisplayName("setUsername получил строку с @ не в начале")
    @Test
    void SetWrongAtSignUsername(){
        User user = new User(tgId);
        IllegalArgumentException atSignInEnd = assertThrows(IllegalArgumentException.class, () ->
            user.setUsername("123@"));

        assertEquals("Username must start with @", atSignInEnd.getMessage());

        IllegalArgumentException atSignInMiddle = assertThrows(IllegalArgumentException.class, () ->
                user.setUsername("1@23"));

        assertEquals("Username must start with @", atSignInMiddle.getMessage());
    }

    @DisplayName("setUsername получил строку без @")
    @Test
    void SetWrongUsername(){
        User user = new User(tgId);
        IllegalArgumentException thrown = assertThrows(IllegalArgumentException.class, () -> user.setUsername("123"));

        assertEquals("Username must start with @", thrown.getMessage());
    }

    @DisplayName("SetNickname нормально работает")
    @Test
    void SetNickname() {
        User user = new User(tgId);
        user.setNickname(nickname);
        assertEquals(nickname, user.getNickname());
    }

    @DisplayName("setNickname получил пустую строчку")
    @Test
    void SetEmptyNickname (){
        User user = new User(tgId);
        IllegalArgumentException thrown = assertThrows(IllegalArgumentException.class, () -> user.setNickname(""));

        assertEquals("Nickname must not be Blank", thrown.getMessage());
    }

    @DisplayName("setUsername получил null")
    @Test
    void setNullNickname(){
        User user = new User(tgId);
        IllegalArgumentException thrown = assertThrows(IllegalArgumentException.class, () ->
                user.setNickname(null));

        assertEquals("Nickname must not be Blank", thrown.getMessage());
    }

    @DisplayName("becomeAdmin нормальная работа")
    @Test
    void becomeAdmin(){
        User user = new User(tgId);
        assertDoesNotThrow(user::becomeAdmin);
        assertTrue(user.isUserAdmin());
    }

    @DisplayName("becomeAdmin user уже админ")
    @Test
    void becomeAdminAlreadyAdmin(){
        User user = new User(tgId);
        user.becomeAdmin();
        assertTrue(user.isUserAdmin());
        IllegalStateException thrown = assertThrows(IllegalStateException.class,user::becomeAdmin);
        assertEquals("User already admin", thrown.getMessage());
    }

    @DisplayName("becomeAdmin нормальная работа")
    @Test
    void becomeNormalUser(){
        User user = new User(tgId);
        user.becomeAdmin();
        assertTrue(user.isUserAdmin());
        assertDoesNotThrow(user::becomeNormalUser);
    }

    @DisplayName("becomeAdmin user уже админ")
    @Test
    void becomeNormalUserAlreadyNormalUser(){
        User user = new User(tgId);
        assertTrue(user.isUserNormalPlayer());
        IllegalStateException thrown = assertThrows(IllegalStateException.class,user::becomeNormalUser);
        assertEquals("User already normal user", thrown.getMessage());
    }

    @DisplayName("Конструктор копирования юзера от перегруженного юзера как должно быть")
    @Test
    void copyUserExtended(){
        User u1 = new User(uAddReference);
        assertEquals(tgId, u1.telegramId);
        assertEquals(username, u1.getUsername());
        assertEquals(nickname, u1.getNickname());
        assertEquals(totalScore, u1.getTotalScore());
        assertTrue(u1.isUserNormalPlayer());
    }

    @DisplayName("Конструктор копирования юзера от юзера как должно быть")
    @Test
    void copyUserBase(){
        User u2 = new User(uBaseReference);
        assertEquals(tgId, u2.telegramId);
        assertEquals("", u2.getNickname());
        assertEquals("", u2.getUsername());
        assertEquals(0, u2.getTotalScore());
        assertTrue(u2.isUserNormalPlayer());
    }

    @DisplayName("Конструктор копирования юзера передали null")
    @Test
    void copyUserNull(){
        assertThrows(IllegalArgumentException.class, () -> {
                new User((Long) null);
        });
    }

    @DisplayName("Выбрасывает IllegalArgumentException, если tgId not Null и isUserReal = false")
    @Test
    void fakeUserButTgIdNotNull(){
        IllegalArgumentException thrown = assertThrows(IllegalArgumentException.class,
                () -> new User(tgId, username, nickname, totalScore, false));
        assertEquals("Telegram id must be null for fake user", thrown.getMessage());
    }

    @DisplayName("Выбрасывает IllegalArgumentException, если tgId Null и isUserReal = true")
    @Test
    void TgIdNullButUserIsReal(){
        IllegalArgumentException thrown = assertThrows(IllegalArgumentException.class,
                () -> new User(null, username, nickname, totalScore, true));
        assertEquals("Telegram id must not be null for real user", thrown.getMessage());
    }

    @DisplayName("Не выбрасывает исключение и isUserReal() == true, если tgId not Null и isUserReal = true")
    @Test
    void realUserWithTgIdDoesNotThrow(){
        User user = assertDoesNotThrow(() -> new User(tgId, username, nickname, totalScore, true));
        assertTrue(user.isUserReal());
        assertEquals(tgId, user.telegramId);
    }

    @DisplayName("Не выбрасывает исключение и isUserReal() == false, если tgId Null и isUserReal = false")
    @Test
    void fakeUserWithNullTgIdDoesNotThrow(){
        User user = assertDoesNotThrow(() -> new User(null, username, nickname, totalScore, false));
        assertFalse(user.isUserReal());
        assertNull(user.telegramId);
    }

    @DisplayName("Конструктор копирования сохраняет isUserReal = false и telegramId == null для фейкового юзера")
    @Test
    void copyUserPreservesFakeFlag(){
        User fake = new User(null, username, nickname, totalScore, false);
        User copy = new User(fake);

        assertFalse(copy.isUserReal());
        assertNull(copy.telegramId);
        assertEquals(username, copy.getUsername());
        assertEquals(nickname, copy.getNickname());
        assertEquals(totalScore, copy.getTotalScore());
    }
}