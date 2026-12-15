package best_quizbot.infrastructure.persistence.mapper;

import best_quizbot.domain.AdminSession;
import best_quizbot.infrastructure.persistence.entity.AdminSessionEntity;
import best_quizbot.infrastructure.persistence.entity.UserEntity;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class AdminSessionMapperTest {

    private final long userId = 42L;
    private final String token = "session-token";

    private AdminSessionMapper mapper;
    private UserEntity persistedUser;
    private LocalDateTime expiresAt;

    @BeforeEach
    void setUp() throws Exception {
        mapper = new AdminSessionMapper();

        persistedUser = new UserEntity(123456789L);
        setId(persistedUser, userId);

        expiresAt = LocalDateTime.of(2026, 12, 31, 23, 59);
    }

    @DisplayName("toDomain переносит token, userId и expiresAt из сущности")
    @Test
    void toDomainMapsFields() {
        AdminSessionEntity entity = new AdminSessionEntity(token, persistedUser, expiresAt);

        AdminSession domain = mapper.toDomain(entity);

        assertEquals(token, domain.token);
        assertEquals(userId, domain.userId);
        assertEquals(expiresAt, domain.expiresAt);
    }

    @DisplayName("toDomain возвращает null, если entity == null")
    @Test
    void toDomainWithNullEntityReturnsNull() {
        assertNull(mapper.toDomain(null));
    }

    @DisplayName("toEntity создаёт AdminSessionEntity с переданными token, user и expiresAt")
    @Test
    void toEntityMapsFields() {
        AdminSessionEntity entity = mapper.toEntity(token, persistedUser, expiresAt);

        assertNotNull(entity);
        assertEquals(token, entity.getToken());
        assertSame(persistedUser, entity.getUser());
        assertEquals(expiresAt, entity.getExpiresAt());
    }

    @DisplayName("toEntity возвращает null, если token == null")
    @Test
    void toEntityWithNulltokenReturnsNull() {
        assertNull(mapper.toEntity(null, persistedUser, expiresAt));
    }

    @DisplayName("toEntity возвращает null, если user == null")
    @Test
    void toEntityWithNullUserReturnsNull() {
        assertNull(mapper.toEntity(token, null, expiresAt));
    }

    @DisplayName("toEntity возвращает null, если expiresAt == null")
    @Test
    void toEntityWithNullExpiresAtReturnsNull() {
        assertNull(mapper.toEntity(token, persistedUser, null));
    }

    private static void setId(UserEntity entity, Long id) throws Exception {
        Field field = UserEntity.class.getDeclaredField("id");
        field.setAccessible(true);
        field.set(entity, id);
    }
}
