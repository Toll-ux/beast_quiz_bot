package best_quizbot.infrastructure.persistence.entity;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.test.context.ActiveProfiles;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("test")
class AdminSessionEntityTest {


    @Autowired
    private TestEntityManager entityManager;
    private AdminSessionEntity adminSessionEntity;

    private UserEntity userEntity;
    private final Long TgId = 123456789L;
    private final String validToken = "validToken";
    private final LocalDateTime expiresAt = LocalDateTime.now();

    @BeforeEach
    void setUp() {
        entityManager.clear();
        userEntity = new UserEntity(TgId);
        userEntity.becomeAdmin();
        adminSessionEntity = new AdminSessionEntity(validToken, userEntity, expiresAt);

        entityManager.persist(userEntity);
        entityManager.persist(adminSessionEntity);
        entityManager.flush();
    }

    @DisplayName("Конструктор выбрасывает исключение при token равном null")
    @Test
    void AdminSessionEntityConstructorWithNullToken(){
        assertThrows(IllegalArgumentException.class,
                () -> new AdminSessionEntity(null, userEntity, expiresAt)
        );
    }

    @DisplayName("Конструктор по умолчанию без параметров не выбрасывает исключений")
    @Test
    void voidConstructor(){
        assertDoesNotThrow(() -> new AdminSessionEntity());
    }

    @DisplayName("Конструктор выбрасывает исключение при пустом token")
    @Test
    void AdminSessionEntityConstructorWithBlankToken(){
        assertThrows(IllegalArgumentException.class,
                () -> new AdminSessionEntity("", userEntity, expiresAt)
        );
        assertThrows(IllegalArgumentException.class,
                () -> new AdminSessionEntity("   ", userEntity, expiresAt)
        );
        assertThrows(IllegalArgumentException.class,
                () -> new AdminSessionEntity("\n\t\t", userEntity, expiresAt)
        );
    }

    @DisplayName("Конструктор выбрасывает исключение при user равном null")
    @Test
    void AdminSessionEntityConstructorWithNullUser(){
        assertThrows(IllegalArgumentException.class,
                () -> new AdminSessionEntity(validToken, null, expiresAt)
        );
    }


    @DisplayName("Конструктор выбрасывает исключение при expiresAt равном null")
    @Test
    void AdminSessionEntityConstructorWithNullExpiresAt(){
        assertThrows(IllegalArgumentException.class,
                () -> new AdminSessionEntity(validToken, userEntity, null)
        );
    }


    @DisplayName("Метод getToken возвращает корректный токен")
    @Test
    void getToken() {
        assertDoesNotThrow(() -> adminSessionEntity.getToken());
        assertNotNull(adminSessionEntity.getToken());
        assertEquals(validToken, adminSessionEntity.getToken());
    }


    @DisplayName("Метод getUser возвращает корректного пользователя")
    @Test
    void getUser() {
        assertDoesNotThrow(() -> adminSessionEntity.getUser());
        assertNotNull(adminSessionEntity.getUser());
        assertEquals(userEntity, adminSessionEntity.getUser());
    }

    @DisplayName("Метод getExpiresAt возвращает корректную дату истечения сессии")
    @Test
    void getExpiresAt(){
        assertDoesNotThrow(() -> adminSessionEntity.getExpiresAt());
        assertNotNull(adminSessionEntity.getExpiresAt());
        assertEquals(expiresAt, adminSessionEntity.getExpiresAt());
    }

    @DisplayName("Метод setExpiresAt выбрасывает исключение при значении null")
    @Test
    void setExpiresAtWithNull(){
        assertThrows(IllegalArgumentException.class,
                () -> adminSessionEntity.setExpiresAt(null)
        );
    }

    @DisplayName("Метод setExpiresAt успешно устанавливает новое валидное значение даты истечения")
    @Test
    void setExpiresAtWithValid(){
        LocalDateTime time = LocalDateTime.now();
        assertDoesNotThrow(() -> adminSessionEntity.setExpiresAt(time));
        assertNotNull(adminSessionEntity.getExpiresAt());
        assertEquals(time, adminSessionEntity.getExpiresAt());
    }

    @DisplayName("Entity успешно сохраняется в базу данных")
    @Test
    void shouldPersistAndLoadAdminSession() {
        Long telegramId = 987654321L;
        String token = "testToken";

        LocalDateTime expiresAt = LocalDateTime.of(
                2026, 12, 31, 23, 59
        );

        UserEntity user = new UserEntity(telegramId);
        user.becomeAdmin();
        AdminSessionEntity session = new AdminSessionEntity(
                token,
                user,
                expiresAt
        );

        entityManager.persist(user);
        entityManager.persist(session);
        entityManager.flush();

        entityManager.clear();

        AdminSessionEntity loadedSession =
                entityManager.find(AdminSessionEntity.class, token);


        assertNotNull(loadedSession);

        assertEquals(token, loadedSession.getToken());
        assertEquals(expiresAt, loadedSession.getExpiresAt());

        assertNotNull(loadedSession.getUser());
        assertEquals(
                telegramId,
                loadedSession.getUser().getTelegram_id()
        );
    }


    @DisplayName("Entity успешно обновляет expiresAt и сохраняет изменения в базу данных")
    @Test
    void shouldUpdateExpiresAtAndPersistChanges() {
        LocalDateTime oldExpiresAt = LocalDateTime.of(
                2026, 12, 10, 12, 0
        );

        LocalDateTime newExpiresAt = LocalDateTime.of(
                2026, 12, 20, 12, 0
        );

        AdminSessionEntity session = new AdminSessionEntity(
                "updateTestToken",
                userEntity,
                oldExpiresAt
        );

        entityManager.persist(userEntity);
        entityManager.persist(session);
        entityManager.flush();

        session.setExpiresAt(newExpiresAt);

        entityManager.flush();
        entityManager.clear();

        AdminSessionEntity loadedSession =
                entityManager.find(
                        AdminSessionEntity.class,
                        "updateTestToken"
                );

        assertNotNull(loadedSession);
        assertEquals(newExpiresAt, loadedSession.getExpiresAt());
    }


    @DisplayName("Entity отклоняет null userId")
    @Test
    void shouldRejectNullUserId() {
        assertThrows(RuntimeException.class, () ->
                entityManager.getEntityManager()
                        .createNativeQuery("""
                        INSERT INTO admin_sessions
                        (token, user_id, expires_at)
                        VALUES ('nullUserToken', NULL, '2026-12-31 23:59:00')
                    """)
                        .executeUpdate()
        );
    }

    @DisplayName("Entity отклоняет null expiresAt")
    @Test
    void shouldRejectNullExpiresAt() {
        Long userId = userEntity.getId();
        assertThrows(RuntimeException.class, () ->
                entityManager.getEntityManager()
                        .createNativeQuery("""
                        INSERT INTO admin_sessions
                        (token, user_id, expires_at)
                        VALUES ('nullExpiresAtToken', %d, NULL)
                    """.formatted(userId))
                        .executeUpdate()
        );
    }

    @DisplayName("Удаление родительского UserEntity каскадно удаляет AdminSessionEntity (ON DELETE CASCADE)")
    @Test
    void deletingUserCascadesToAdminSession() {
        String token = adminSessionEntity.getToken();

        entityManager.remove(entityManager.find(UserEntity.class, userEntity.getId()));
        entityManager.flush();
        entityManager.clear();

        assertNull(entityManager.find(UserEntity.class, userEntity.getId()));
        assertNull(entityManager.find(AdminSessionEntity.class, token));
    }

    @DisplayName("Разжалование юзера (становится NORMAL_PLAYER) триггером удаляет его admin_sessions")
    @Test
    void demotingUserDeletesAdminSessions() {
        String token = adminSessionEntity.getToken();
        assertNotNull(entityManager.find(AdminSessionEntity.class, token));

        userEntity.becomeNormalUser();
        entityManager.flush();
        entityManager.clear();

        assertNull(entityManager.find(AdminSessionEntity.class, token),
                "Триггер trg_delete_admin_sessions_on_demote должен удалить сессию при разжаловании");
        assertNotNull(entityManager.find(UserEntity.class, userEntity.getId()), "Сам юзер при разжаловании не удаляется");
    }
}