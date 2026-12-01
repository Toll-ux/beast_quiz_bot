package best_quizbot.infrastructure.persistence.mapper;

import best_quizbot.domain.User;
import best_quizbot.domain.UserPermissions;
import best_quizbot.infrastructure.persistence.entity.UserEntity;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class UserMapperTest {

    private final long telegram_id = 123456789L;
    private UserMapper userMapper;
    private UserEntity userEntity;
    private User user;

    @BeforeEach
    void setUp() {
        userMapper = new UserMapper();
    }

    @AfterEach
    void afterTest() {
        if (user != null && userEntity != null) {
            assertEquals(telegram_id, userEntity.getTelegram_id());
            assertEquals(user.getUsername(), userEntity.getUsername());
            assertEquals(user.getNickname(), userEntity.getNickname());
            assertEquals(user.getTotalScore(), userEntity.getTotalScore());
            assertEquals(user.isUserAdmin(), userEntity.getPermissions() == UserPermissions.ADMIN);
        }
    }

    @DisplayName("toEntity обычный пользователь с непустыми полями и положительным счетом")
    @Test
    void toEntityNormalUser() {
        user = new User(telegram_id, "@username", "nickname", 10);
        userEntity = userMapper.toEntity(user);
    }

    @DisplayName("toEntity пользователь-админ")
    @Test
    void toEntityAdminUser() {
        user = new User(telegram_id, "@username", "nickname", 10);
        user.becomeAdmin();
        userEntity = userMapper.toEntity(user);
    }

    @DisplayName("toEntity пользователь == null возвращает null")
    @Test
    void toEntityNullUser() {
        user = null;
        userEntity = userMapper.toEntity(user);
        assertNull(userEntity);
    }

    @DisplayName("toEntity пустые username и nickname, нулевой счет")
    @Test
    void toEntityBlankUsernameAndNicknameAndZeroScore() {
        user = new User(telegram_id, "", "", 0);
        userEntity = userMapper.toEntity(user);
    }


    @DisplayName("toDomain дефолтные значения (пустые username/nickname, нулевой счет)")
    @Test
    void toDomain() {
        userEntity = new UserEntity(telegram_id);
        user = userMapper.toDomain(userEntity);
    }

    @DisplayName("toDomain сущность-админ")
    @Test
    void toDomainAdmin() {
        userEntity = new UserEntity(telegram_id);
        userEntity.becomeAdmin();
        user = userMapper.toDomain(userEntity);
    }

    @DisplayName("toDomain сущность == null возвращает null")
    @Test
    void toDomainNullUser() {
        userEntity = null;
        user = userMapper.toDomain(userEntity);
        assertNull(user);
    }

    @DisplayName("toDomain заполненная сущность с непустыми username, nickname и положительным счетом")
    @Test
    void toDomainFullEntity(){
        userEntity = new UserEntity(telegram_id);
        userEntity.setUsername("@username");
        userEntity.setNickname("nickname");
        userEntity.setTotalScore(10);
        user = userMapper.toDomain(userEntity);
    }

    @DisplayName("updateEntity выбрасывает исключение при null user и null entity")
    @Test
    void updateEntityNull(){
        user = new User(telegram_id, "", "", 0);
        userEntity = new UserEntity(telegram_id);
        assertThrows(IllegalArgumentException.class, () -> userMapper.updateEntity(null, userEntity));
        assertThrows(IllegalArgumentException.class, () -> userMapper.updateEntity(user, null));
    }

    @DisplayName("updateEntity переносит в сущность данные обычного пользователя")
    @Test
    void updateEntityFullUser(){
        user = new User(telegram_id, "@username", "nickname", 10);
        userEntity = new UserEntity(telegram_id);
        userMapper.updateEntity(user, userEntity);
    }

    @DisplayName("updateEntity переносит в сущность данные пользователя-админа")
    @Test
    void updateEntityUserAdmin(){
        user = new User(telegram_id, "@username", "nickname", 10);
        user.becomeAdmin();
        userEntity = new UserEntity(telegram_id);
        userMapper.updateEntity(user, userEntity);
    }
}
