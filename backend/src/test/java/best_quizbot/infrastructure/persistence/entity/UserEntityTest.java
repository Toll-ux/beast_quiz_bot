package best_quizbot.infrastructure.persistence.entity;

import best_quizbot.domain.UserPermissions;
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
class UserEntityTest {

    @Autowired
    private TestEntityManager entityManager;
    private UserEntity userEntity;

    @BeforeEach
    void setUp() {
        userEntity = new UserEntity(123456789L);

        entityManager.persist(userEntity);
        entityManager.flush();
    }

    @DisplayName("Проверка значений полей по умолчанию")
    @Test
    void shouldHaveDefaultValues() {
        assertEquals("", userEntity.getUsername());
        assertEquals("", userEntity.getNickname());
        assertEquals(UserPermissions.NORMAL_PLAYER,
                userEntity.getPermissions());
        assertEquals(0, userEntity.getTotalScore());
        assertTrue(userEntity.isUserReal());
        assertFalse(userEntity.isArchived());
        assertNull(userEntity.getArchivedAt());
    }

    @DisplayName("Пользователь получает сгенерированный ID")
    @Test
    void shouldGenerateId() {
        assertNotNull(userEntity.getId());
    }

    @DisplayName("Пользователь правильно сохраняется и загружается")
    @Test
    void shouldSaveAndLoadUser() {
        userEntity.setUsername("@test_user");
        userEntity.setNickname("Test User");
        userEntity.setPermissions(UserPermissions.ADMIN);
        userEntity.setTotalScore(100);

        entityManager.flush();
        entityManager.clear();

        UserEntity foundUser = entityManager.find(
                UserEntity.class,
                userEntity.getId()
        );

        assertNotNull(foundUser);
        assertEquals(123456789L, foundUser.getTelegram_id());
        assertEquals("@test_user", foundUser.getUsername());
        assertEquals("Test User", foundUser.getNickname());
        assertEquals(UserPermissions.ADMIN, foundUser.getPermissions());
        assertEquals(100, foundUser.getTotalScore());
        assertTrue(foundUser.isUserReal());
    }


    @DisplayName("Username начинается с @")
    @Test
    void shouldRejectUsernameWithoutAt() {
        assertThrows(IllegalArgumentException.class,
                () -> userEntity.setUsername("test_user"));
    }

    @DisplayName("Username не должен быть null")
    @Test
    void shouldRejectNullUsername() {
        assertThrows(IllegalArgumentException.class,
                () -> userEntity.setUsername(null));
    }

    @DisplayName("Nickname не может быть null или blank")
    @Test
    void shouldRejectInvalidNickname() {
        assertThrows(IllegalArgumentException.class,
                () -> userEntity.setNickname(null));

        assertThrows(IllegalArgumentException.class,
                () -> userEntity.setNickname(""));

        assertThrows(IllegalArgumentException.class,
                () -> userEntity.setNickname("   "));
    }

    @DisplayName("Score не может быть отрицательным")
    @Test
    void shouldRejectNegativeTotalScore() {
        assertThrows(IllegalArgumentException.class,
                () -> userEntity.setTotalScore(-1));

        assertThrows(IllegalArgumentException.class,
                () -> userEntity.updateTotalScore(-1));
    }

    @DisplayName("updateTotalScore увеличивает totalScore")
    @Test
    void shouldUpdateTotalScore() {
        userEntity.setTotalScore(100);
        userEntity.updateTotalScore(50);

        assertEquals(150, userEntity.getTotalScore());
    }

    @DisplayName("setTotalScore меняет старый score на новый")
    @Test
    void shouldSetNewTotalScore(){
        userEntity.setTotalScore(100);
        userEntity.setTotalScore(200);
        assertEquals(200,userEntity.getTotalScore() );
    }

    @DisplayName("setTotalScore не может поменять totalScore на меньшее значение")
    @Test
    void shouldRejectLesserTotalScore() {
        userEntity.setTotalScore(100);
        assertThrows(IllegalArgumentException.class,
                () -> userEntity.setTotalScore(10));
    }

    @DisplayName("Permissions не могут быть null")
    @Test
    void shouldRejectNullPermissions() {
        assertThrows(IllegalArgumentException.class,
                () -> userEntity.setPermissions(null));
    }

    @DisplayName("NORMAL_PLAYER переопределяется в ADMIN")
    @Test
    void shouldBecomeAdmin() {
        userEntity.becomeAdmin();

        assertEquals(UserPermissions.ADMIN,
                userEntity.getPermissions());
    }

    @DisplayName("Повторное определение ADMIN не работает")
    @Test
    void shouldRejectBecomingAdminTwice() {
        userEntity.becomeAdmin();

        assertThrows(IllegalStateException.class,
                () -> userEntity.becomeAdmin());
    }

    @DisplayName("ADMIN переопределяется в NORMAL_PLAYER")
    @Test
    void shouldBecomeNormalUser() {
        userEntity.becomeAdmin();
        userEntity.becomeNormalUser();

        assertEquals(UserPermissions.NORMAL_PLAYER,
                userEntity.getPermissions());
    }

    @DisplayName("Повторное определение NORMAL_PLAYER не работает")
    @Test
    void shouldRejectBecomingNormalUserTwice() {
        assertThrows(IllegalStateException.class,
                () -> userEntity.becomeNormalUser());
    }

    @DisplayName("setUserReal переключает флаг isUserReal")
    @Test
    void setUserReal() {
        assertTrue(userEntity.isUserReal());
        userEntity.setUserReal(false);
        assertFalse(userEntity.isUserReal());
        userEntity.setUserReal(true);
        assertTrue(userEntity.isUserReal());
    }
    @DisplayName("Фейковый юзер (telegramId == null, isUserReal == false) сохраняется и загружается из БД")
    @Test
    void shouldSaveAndLoadFakeUser() {
        UserEntity fakeUser = new UserEntity((Long) null);
        fakeUser.setUserReal(false);
        fakeUser.setUsername("@fake");
        fakeUser.setNickname("Fake User");
        entityManager.persist(fakeUser);
        entityManager.flush();
        entityManager.clear();
        UserEntity foundFakeUser = entityManager.find(
                UserEntity.class,
                fakeUser.getId()
        );
        assertNotNull(foundFakeUser);
        assertNull(foundFakeUser.getTelegram_id());
        assertFalse(foundFakeUser.isUserReal());
        assertEquals("@fake", foundFakeUser.getUsername());
        assertEquals("Fake User", foundFakeUser.getNickname());
    }

    @DisplayName("archive помечает пользователя архивным")
    @Test
    void archive() {
        LocalDateTime archiveTime = LocalDateTime.of(2026, 12, 15, 12, 30);

        assertFalse(userEntity.isArchived());
        assertNull(userEntity.getArchivedAt());

        userEntity.archive(archiveTime);

        assertTrue(userEntity.isArchived());
        assertEquals(archiveTime, userEntity.getArchivedAt());
    }

    @DisplayName("archive с null-временем бросает исключение")
    @Test
    void archiveWithNullTime() {
        assertThrows(
                IllegalArgumentException.class,
                () -> userEntity.archive(null)
        );

        assertFalse(userEntity.isArchived());
        assertNull(userEntity.getArchivedAt());
    }

    @DisplayName("Повторный archive не меняет время первой архивации")
    @Test
    void archive_calledTwice_keepsFirstArchiveTime() {
        LocalDateTime firstArchiveTime = LocalDateTime.of(2026, 12, 15, 12, 30);
        LocalDateTime secondArchiveTime = LocalDateTime.of(2027, 12, 13, 20, 30);

        userEntity.archive(firstArchiveTime);
        userEntity.archive(secondArchiveTime);

        assertTrue(userEntity.isArchived());
        assertEquals(firstArchiveTime, userEntity.getArchivedAt());
    }

    @DisplayName("restore на активном пользователе ничего не меняет")
    @Test
    void restore_onActiveUser_doesNothing() {
        assertNull(userEntity.getArchivedAt());
        userEntity.restore();
        assertNull(userEntity.getArchivedAt());
    }

    @DisplayName("restore снимает признак архивации")
    @Test
    void restore_clearsArchivedAt() {
        LocalDateTime archiveTime = LocalDateTime.of(2026, 12, 15, 12, 30);

        userEntity.archive(archiveTime);
        assertEquals(archiveTime, userEntity.getArchivedAt());

        userEntity.restore();

        assertFalse(userEntity.isArchived());
        assertNull(userEntity.getArchivedAt());
    }

    @DisplayName("Архивный пользователь сохраняется и загружается с archivedAt")
    @Test
    void shouldSaveAndLoadArchivedUser() {
        LocalDateTime archiveTime = LocalDateTime.of(2026, 12, 15, 12, 30);
        userEntity.archive(archiveTime);

        entityManager.flush();
        entityManager.clear();

        UserEntity foundUser = entityManager.find(
                UserEntity.class,
                userEntity.getId()
        );

        assertNotNull(foundUser);
        assertTrue(foundUser.isArchived());
        assertEquals(archiveTime, foundUser.getArchivedAt());
    }
}