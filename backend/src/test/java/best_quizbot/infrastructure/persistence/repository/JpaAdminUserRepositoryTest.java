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
        repository.updateUser(new AdminUserView(id, updated));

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
        repository.updateUser(new AdminUserView(id, updated));

        AdminUserView reloaded = repository.getUserById(id).orElseThrow();
        assertEquals("@newReal", reloaded.user().getUsername());
        assertEquals(77, reloaded.user().getTotalScore());
        assertEquals(555L, reloaded.user().telegramId);
    }


    @DisplayName("deleteUserById удаляет фейкового юзера")
    @Test
    void deleteUserById_deletesFakeUser() {
        repository.createFakeUser(new User(null, "@fake", "fakeNick", 0, false));
        long id = repository.getAllUsers().get(0).id();

        repository.deleteUserById(id);

        assertTrue(repository.getAllUsers().isEmpty());
    }


    @DisplayName("deleteUserById удаляет настоящего юзера")
    @Test
    void deleteUserById_deletesRealUser() {
        var entity = springDataRepo.save(new best_quizbot.infrastructure.persistence.entity.UserEntity(555L));
        long id = entity.getId();

        repository.deleteUserById(id);

        assertTrue(repository.getAllUsers().isEmpty());
    }


    @DisplayName("deleteUserById бросает исключение для несуществующего id")
    @Test
    void deleteUserById_throwsForMissingId() {
        assertThrows(IllegalArgumentException.class, () -> repository.deleteUserById(999999L));
    }


    @DisplayName("getUserById возвращает Optional.empty() для несуществующего id")
    @Test
    void getUserById_returnsEmptyForMissingId() {
        Optional<AdminUserView> found = repository.getUserById(999999L);
        assertTrue(found.isEmpty());
    }
}
