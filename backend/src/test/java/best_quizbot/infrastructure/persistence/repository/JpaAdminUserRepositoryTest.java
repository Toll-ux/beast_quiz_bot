package best_quizbot.infrastructure.persistence.repository;

import best_quizbot.application.port.AdminUserView;
import best_quizbot.domain.User;
import best_quizbot.infrastructure.persistence.mapper.UserMapper;
import best_quizbot.infrastructure.persistence.repository.springdata.SpringDataUserRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest
@ActiveProfiles("test")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({JpaAdminUserRepository.class, UserMapper.class})
class JpaAdminUserRepositoryTest {

    @Autowired
    private JpaAdminUserRepository repository;

    @Autowired
    private SpringDataUserRepository springDataRepo;

    LocalDateTime time = LocalDateTime.now();

    @BeforeEach
    void setUp() {
        springDataRepo.deleteAll();
    }


    @DisplayName("getAllUsers возвращает id и для реального, и для фейкового юзера")
    @Test
    void getAllUsers_returnsIdForBoth() {
        repository.createFakeUser(new User(null, "@fake", "fakeNick", 0, false));
        springDataRepo.save(new best_quizbot.infrastructure.persistence.entity.UserEntity(555L));

        List<AdminUserView> all = repository.getAllUsers();

        assertEquals(2, all.size());
        assertTrue(all.stream().allMatch(v -> v.id() > 0));
        assertTrue(all.stream().anyMatch(v -> v.user().telegramId == null && !v.user().isUserReal()));
        assertTrue(all.stream().anyMatch(v -> Long.valueOf(555L).equals(v.user().telegramId) && v.user().isUserReal()));
    }


    @DisplayName("getUserById находит фейкового юзера по db id, хотя telegramId == null")
    @Test
    void getUserById_findsFakeUser() {
        repository.createFakeUser(new User(null, "@fake", "fakeNick", 0, false));
        long id = repository.getAllUsers().get(0).id();

        Optional<AdminUserView> found = repository.getUserById(id);

        assertTrue(found.isPresent());
        assertNull(found.get().user().telegramId);
        assertFalse(found.get().user().isUserReal());
    }

    @DisplayName("createFakeUser не позволяет создать юзера, если передан null")
    @Test
    void createFakeUser_doesNotAllowNullUser() {
        IllegalArgumentException  exp = assertThrows(IllegalArgumentException.class, () -> repository.createFakeUser(null));
        assertEquals("User cannot be null", exp.getMessage());
    }

    @DisplayName("createFakeUser не позволяет создать фейкового юзера из настоящего")
    @Test
    void createFakeUser_doesNotAllowRealUser() {
        IllegalArgumentException  exp = assertThrows(IllegalArgumentException.class, () -> repository.createFakeUser(new User(1L, "@fake", "fakeNick", 0, true)));
        assertEquals("createFakeUser can only create a fake user: telegramId must be null and isUserReal must be false", exp.getMessage());
    }

    @DisplayName("updateUser не позволяет обновить юзера если AdminUserView == null")
    @Test
    void updateUser_doesNotAllowNullAdminView() {
        IllegalArgumentException exp = assertThrows(IllegalArgumentException.class, () -> repository.updateUser(null));
        assertEquals("User cannot be null", exp.getMessage());
    }

    @DisplayName("updateUser по id обновляет данные фейкового юзера")
    @Test
    void updateUser_updatesFakeUserById() {
        repository.createFakeUser(new User(null, "@fake", "fakeNick", 0, false));
        long id = repository.getAllUsers().get(0).id();

        User updated = new User(null, "@newFake", "newNick", 50, false);
        repository.updateUser(new AdminUserView(id, updated, time));

        AdminUserView reloaded = repository.getUserById(id).orElseThrow();
        assertEquals("@newFake", reloaded.user().getUsername());
        assertEquals("newNick", reloaded.user().getNickname());
        assertEquals(50, reloaded.user().getTotalScore());
    }


    @DisplayName("updateUser по id обновляет данные настоящего юзера")
    @Test
    void updateUser_updatesRealUserById() {
        var entity = springDataRepo.save(new best_quizbot.infrastructure.persistence.entity.UserEntity(555L));
        long id = entity.getId();

        User updated = new User(555L, "@newReal", "newRealNick", 77, true);
        repository.updateUser(new AdminUserView(id, updated, time));

        AdminUserView reloaded = repository.getUserById(id).orElseThrow();
        assertEquals("@newReal", reloaded.user().getUsername());
        assertEquals(77, reloaded.user().getTotalScore());
        assertEquals(555L, reloaded.user().telegramId);
    }


    @DisplayName("archiveUserById архивирует фейкового юзера")
    @Test
    void archiveUserById_archivesFakeUser() {
        repository.createFakeUser(new User(null, "@fake", "fakeNick", 0, false));
        long id = repository.getAllUsers().get(0).id();

        repository.archiveUserById(id);

        assertNotNull(springDataRepo.findById(id).orElseThrow().getArchivedAt());
    }


    @DisplayName("archiveUserById архивирует настоящего юзера")
    @Test
    void archiveUserById_archivesRealUser() {
        var entity = springDataRepo.save(new best_quizbot.infrastructure.persistence.entity.UserEntity(555L));
        long id = entity.getId();

        repository.archiveUserById(id);

        assertNotNull(springDataRepo.findById(id).orElseThrow().getArchivedAt());
    }


    @DisplayName("archiveUserById бросает исключение для несуществующего id")
    @Test
    void archiveUserById_throwsForMissingId() {
        IllegalArgumentException exp = assertThrows(IllegalArgumentException.class, () -> repository.archiveUserById(999999L));
        assertEquals("User with id in db 999999 not found", exp.getMessage());
    }


    @DisplayName("Архивный юзер остаётся в БД, а не удаляется физически")
    @Test
    void archiveUserById_archivedUserRemainsInDatabase() {
        var entity = springDataRepo.save(new best_quizbot.infrastructure.persistence.entity.UserEntity(555L));
        long id = entity.getId();

        repository.archiveUserById(id);

        /// Строка на месте - поэтому ссылки из quiz_sessions не рвутся
        assertTrue(springDataRepo.findById(id).isPresent());
        assertNotNull(springDataRepo.findById(id).orElseThrow().getArchivedAt());
        assertEquals(1, repository.getAllUsers().size());
    }


    @DisplayName("getUserById возвращает архивного юзера с временем архивации")
    @Test
    void getUserById_returnsArchivedUserWithArchivedAt() {
        var entity = springDataRepo.save(new best_quizbot.infrastructure.persistence.entity.UserEntity(555L));
        long id = entity.getId();

        repository.archiveUserById(id);

        AdminUserView found = repository.getUserById(id).orElseThrow();

        /// Архивные от админа не скрываются - иначе их нельзя было бы восстановить
        assertNotNull(found);
        assertEquals(id, found.id());
        assertNotNull(found.archivedAt());
    }


    @DisplayName("getUserById возвращает существующего неархивного юзера")
    @Test
    void getUserById_returnsActiveUser() {
        var entity = springDataRepo.save(new best_quizbot.infrastructure.persistence.entity.UserEntity(555L));
        long id = entity.getId();

        AdminUserView found = repository.getUserById(id).orElseThrow();

        assertNotNull(found);
        assertEquals(id, found.id());
        assertNull(found.archivedAt());
    }


    @DisplayName("getAllUsers возвращает и архивных, и активных юзеров")
    @Test
    void getAllUsers_includesArchivedUsers() {
        var firstEntity = springDataRepo.save(new best_quizbot.infrastructure.persistence.entity.UserEntity(111L));
        springDataRepo.save(new best_quizbot.infrastructure.persistence.entity.UserEntity(222L));

        List<AdminUserView> beforeArchiving = repository.getAllUsers();
        assertEquals(2, beforeArchiving.size());

        repository.archiveUserById(firstEntity.getId());

        List<AdminUserView> afterArchiving = repository.getAllUsers();

        /// Список не сокращается: меняется только статус архивации у одного юзера
        assertEquals(2, afterArchiving.size());
        assertEquals(1, afterArchiving.stream().filter(v -> v.archivedAt() != null).count());
        assertEquals(1, afterArchiving.stream().filter(v -> v.archivedAt() == null).count());
    }


    @DisplayName("restoreUserById снимает архивацию")
    @Test
    void restoreUserById_clearsArchivedAt() {
        var entity = springDataRepo.save(new best_quizbot.infrastructure.persistence.entity.UserEntity(555L));
        long id = entity.getId();

        repository.archiveUserById(id);
        assertNotNull(repository.getUserById(id).orElseThrow().archivedAt());

        repository.restoreUserById(id);

        assertNull(repository.getUserById(id).orElseThrow().archivedAt());
    }


    @DisplayName("restoreUserById для неизвестного id бросает IllegalArgumentException")
    @Test
    void restoreUserById_unknownId_throws() {
        IllegalArgumentException exp = assertThrows(
                IllegalArgumentException.class,
                () -> repository.restoreUserById(999999L)
        );

        assertEquals("User with id in db 999999 not found", exp.getMessage());
    }


    @DisplayName("getUserById возвращает Optional.empty() для несуществующего id")
    @Test
    void getUserById_returnsEmptyForMissingId() {
        Optional<AdminUserView> found = repository.getUserById(999999L);
        assertTrue(found.isEmpty());
    }
}
