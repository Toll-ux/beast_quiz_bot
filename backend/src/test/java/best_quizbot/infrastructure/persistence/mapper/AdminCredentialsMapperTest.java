package best_quizbot.infrastructure.persistence.mapper;

import best_quizbot.domain.AdminCredentials;
import best_quizbot.infrastructure.persistence.entity.AdminCredentialsEntity;
import best_quizbot.infrastructure.persistence.entity.UserEntity;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;

import static org.junit.jupiter.api.Assertions.*;

class AdminCredentialsMapperTest {

    private final long userId = 42L;
    private final String passwordHash = "hashed-password";

    private AdminCredentialsMapper mapper;
    private UserEntity persistedUser;

    @BeforeEach
    void setUp() throws Exception {
        mapper = new AdminCredentialsMapper();

        persistedUser = new UserEntity(123456789L);
        setId(persistedUser, userId);
    }

    @DisplayName("toDomain переносит userId и passwordHash из сущности")
    @Test
    void toDomainMapsFields() {
        AdminCredentialsEntity entity = new AdminCredentialsEntity(persistedUser, passwordHash);

        AdminCredentials domain = mapper.toDomain(entity);

        assertEquals(userId, domain.getUserId());
        assertEquals(passwordHash, domain.getPasswordHash());
    }

    @DisplayName("toDomain переносит passwordHash == null (пароль ещё не задан)")
    @Test
    void toDomainMapsNullPasswordHash() {
        AdminCredentialsEntity entity = new AdminCredentialsEntity(persistedUser, null);

        AdminCredentials domain = mapper.toDomain(entity);

        assertEquals(userId, domain.getUserId());
        assertNull(domain.getPasswordHash());
    }

    @DisplayName("toDomain возвращает null, если entity == null")
    @Test
    void toDomainWithNullEntityReturnsNull() {
        assertNull(mapper.toDomain(null));
    }

    @DisplayName("toEntity переносит passwordHash из domain и связывает с переданным UserEntity")
    @Test
    void toEntityMapsFields() {
        AdminCredentials domain = new AdminCredentials(userId, passwordHash);

        AdminCredentialsEntity entity = mapper.toEntity(domain, persistedUser);

        assertEquals(userId, entity.getUserId());
        assertEquals(passwordHash, entity.getPasswordHash());
    }

    @DisplayName("toEntity переносит passwordHash == null (пароль ещё не задан)")
    @Test
    void toEntityMapsNullPasswordHash() {
        AdminCredentials domain = new AdminCredentials(userId, null);

        AdminCredentialsEntity entity = mapper.toEntity(domain, persistedUser);

        assertEquals(userId, entity.getUserId());
        assertNull(entity.getPasswordHash());
    }

    @DisplayName("toEntity возвращает null, если domain == null")
    @Test
    void toEntityWithNullDomainReturnsNull() {
        assertNull(mapper.toEntity(null, persistedUser));
    }

    @DisplayName("toEntity пробрасывает исключение AdminCredentialsEntity, если user == null")
    @Test
    void toEntityWithNullUserPropagatesException() {
        AdminCredentials domain = new AdminCredentials(userId, passwordHash);

        assertThrows(IllegalArgumentException.class,
                () -> mapper.toEntity(domain, null));
    }

    private static void setId(UserEntity entity, Long id) throws Exception {
        Field field = UserEntity.class.getDeclaredField("id");
        field.setAccessible(true);
        field.set(entity, id);
    }
}
