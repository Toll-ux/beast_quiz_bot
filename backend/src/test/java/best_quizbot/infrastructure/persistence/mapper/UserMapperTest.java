package best_quizbot.infrastructure.persistence.mapper;

import best_quizbot.application.port.AdminUserView;
import best_quizbot.domain.User;
import best_quizbot.domain.UserPermissions;
import best_quizbot.infrastructure.persistence.entity.UserEntity;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.time.LocalDateTime;
import java.util.Optional;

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
            assertEquals(user.telegramId, userEntity.getTelegram_id());
            assertEquals(user.getUsername(), userEntity.getUsername());
            assertEquals(user.getNickname(), userEntity.getNickname());
            assertEquals(user.getTotalScore(), userEntity.getTotalScore());
            assertEquals(user.isUserAdmin(), userEntity.getPermissions() == UserPermissions.ADMIN);
            assertEquals(user.isUserReal(), userEntity.isUserReal());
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

    @DisplayName("toEntity фейковый пользователь (telegramId == null, isUserReal == false)")
    @Test
    void toEntityFakeUser() {
        user = new User(null, "@fakeUser", "fakeNick", 0, false);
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

    @DisplayName("toDomain фейковая сущность (telegramId == null, isUserReal == false)")
    @Test
    void toDomainFakeUser() {
        userEntity = new UserEntity((Long) null);
        userEntity.setUserReal(false);
        userEntity.setUsername("@fakeUser");
        userEntity.setNickname("fakeNick");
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

    @DisplayName("updateEntity переносит в сущность данные фейкового пользователя")
    @Test
    void updateEntityFakeUser(){
        user = new User(null, "@fakeUser", "fakeNick", 0, false);
        userEntity = new UserEntity((Long) null);
        userEntity.setUserReal(false);
        userMapper.updateEntity(user, userEntity);
    }

    @DisplayName("toAdminView возвращает db-id сущности вместе со смаппленными данными пользователя")
    @Test
    void toAdminViewMapsEntityIdAndUser() throws Exception {
        UserEntity entity = new UserEntity(telegram_id);
        entity.setUsername("@username");
        entity.setNickname("nickname");
        entity.setTotalScore(10);
        setId(entity, 42L);

        AdminUserView view = userMapper.toAdminView(entity);

        assertEquals(42L, view.id());
        assertEquals(telegram_id, view.user().telegramId);
        assertEquals("@username", view.user().getUsername());
        assertEquals("nickname", view.user().getNickname());
        assertEquals(10, view.user().getTotalScore());
        assertTrue(view.user().isUserReal());
    }

    @DisplayName("toAdminView возвращает db-id и данные фейкового пользователя")
    @Test
    void toAdminViewMapsFakeUser() throws Exception {
        UserEntity entity = new UserEntity((Long) null);
        entity.setUserReal(false);
        setId(entity, 7L);

        AdminUserView view = userMapper.toAdminView(entity);

        assertEquals(7L, view.id());
        assertNull(view.user().telegramId);
        assertFalse(view.user().isUserReal());
    }

    @DisplayName("toAdminView возвращает null, если entity == null")
    @Test
    void toAdminViewWithNullEntityReturnsNull() {
        assertNull(userMapper.toAdminView(null));
    }

    @DisplayName("toActiveDomain возвращает пользователя для неархивной сущности")
    @Test
    void toActiveDomainReturnsUserForActiveEntity() {
        UserEntity entity = new UserEntity(telegram_id);
        entity.setUsername("@username");
        entity.setNickname("nickname");

        Optional<User> result = userMapper.toActiveDomain(entity);

        assertTrue(result.isPresent());
        assertEquals(telegram_id, result.get().telegramId);
        assertEquals("@username", result.get().getUsername());
    }

    @DisplayName("toActiveDomain возвращает empty для архивной сущности")
    @Test
    void toActiveDomainReturnsEmptyForArchivedEntity() {
        UserEntity entity = new UserEntity(telegram_id);
        entity.archive(LocalDateTime.of(2026, 12, 15, 12, 30));

        assertTrue(userMapper.toActiveDomain(entity).isEmpty());
    }

    @DisplayName("toActiveDomain возвращает empty, если entity == null")
    @Test
    void toActiveDomainReturnsEmptyForNullEntity() {
        assertTrue(userMapper.toActiveDomain(null).isEmpty());
    }

    private void setId(UserEntity entity, Long id) throws Exception {
        Field field = UserEntity.class.getDeclaredField("id");
        field.setAccessible(true);
        field.set(entity, id);
    }
}
