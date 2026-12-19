package best_quizbot.infrastructure.persistence.repository;

import best_quizbot.application.user.dto.LeaderboardEntry;
import best_quizbot.domain.User;
import best_quizbot.infrastructure.persistence.entity.UserEntity;
import best_quizbot.infrastructure.persistence.mapper.UserMapper;
import best_quizbot.infrastructure.persistence.repository.springdata.SpringDataUserRepository;

import jakarta.persistence.EntityManager;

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
import java.util.NoSuchElementException;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest
@ActiveProfiles("test")
@AutoConfigureTestDatabase(
        replace = AutoConfigureTestDatabase.Replace.NONE
)
@Import({JpaUserRepository.class, UserMapper.class})
class JpaUserRepositoryTest {

    private static final long TG_ID = 123333;
    private static final String USERNAME = "@qwer";
    private static final String NICKNAME = "alex123";
    private static final int TOTAL_SCORE = 123;

    @Autowired
    private JpaUserRepository repository;

    @Autowired
    private SpringDataUserRepository springDataRepo;

    @Autowired
    private EntityManager entityManager;

    @BeforeEach
    void setUp() {
        springDataRepo.deleteAll();
    }

    @DisplayName("Поиск пользователя, пользователь существует")
    @Test
    void findExistingUser() {
        User user = new User(
                TG_ID, USERNAME, NICKNAME, TOTAL_SCORE
        );

        repository.saveUserInfo(user);

        Optional<User> found =
                repository.findUserByTelegramId(TG_ID);

        assertTrue(found.isPresent());
        assertEquals(TG_ID, found.get().telegramId);
        assertEquals(USERNAME, found.get().getUsername());
        assertEquals(NICKNAME, found.get().getNickname());
        assertEquals(TOTAL_SCORE, found.get().getTotalScore());
        assertTrue(found.get().isUserNormalPlayer());
    }

    @DisplayName("Поиск пользователя, пользователя нет")
    @Test
    void findNonExistingUser() {
        assertTrue(
                repository.findUserByTelegramId(TG_ID).isEmpty()
        );
    }

    @DisplayName("Ошибка поиска пользователя с отрицательным Telegram ID")
    @Test
    void findUserNegativeTelegramId() {
        assertThrows(
                IllegalArgumentException.class,
                () -> repository.findUserByTelegramId(-1)
        );
    }

    @DisplayName("Ошибка поиска пользователя с нулевым Telegram ID")
    @Test
    void findUserZeroTelegramId() {
        assertThrows(
                IllegalArgumentException.class,
                () -> repository.findUserByTelegramId(0)
        );
    }

    @DisplayName("Сохранение нового пользователя")
    @Test
    void saveNewUser() {
        User user = new User(
                TG_ID, USERNAME, NICKNAME, TOTAL_SCORE
        );

        repository.saveUserInfo(user);

        entityManager.flush();
        entityManager.clear();

        Optional<User> found =
                repository.findUserByTelegramId(TG_ID);

        assertTrue(found.isPresent());
        assertEquals(TG_ID, found.get().telegramId);
        assertEquals(USERNAME, found.get().getUsername());
        assertEquals(NICKNAME, found.get().getNickname());
        assertEquals(TOTAL_SCORE, found.get().getTotalScore());
        assertTrue(found.get().isUserNormalPlayer());
    }

    @DisplayName("Ошибка сохранения null пользователя")
    @Test
    void saveNullUser() {
        IllegalArgumentException thrown = assertThrows(
                IllegalArgumentException.class,
                () -> repository.saveUserInfo(null)
        );

    }

    @DisplayName("Ошибка сохранения пользователя с уже существующим ID")
    @Test
    void saveExistingUser() {
        User user = new User(
                TG_ID, USERNAME, NICKNAME, TOTAL_SCORE
        );

        repository.saveUserInfo(user);

        assertThrows(
                IllegalStateException.class,
                () -> repository.saveUserInfo(user)
        );
    }

    @DisplayName("Изменение исходного пользователя не меняет сохранённые данные")
    @Test
    void changeSavedUserDoesNotChangeDatabase() {
        User user = new User(
                TG_ID, USERNAME, NICKNAME, TOTAL_SCORE
        );

        repository.saveUserInfo(user);

        user.setNickname("new nickname");
        user.setUsername("@newUsername");
        user.updateTotalScore(TOTAL_SCORE + 10);
        user.becomeAdmin();

        entityManager.flush();
        entityManager.clear();

        User saved =
                repository.findUserByTelegramId(TG_ID).orElseThrow();

        assertEquals(NICKNAME, saved.getNickname());
        assertEquals(USERNAME, saved.getUsername());
        assertEquals(TOTAL_SCORE, saved.getTotalScore());
        assertTrue(saved.isUserNormalPlayer());
    }

    @DisplayName("Обновление данных существующего пользователя")
    @Test
    void updateExistingUser() {
        User old = new User(
                TG_ID, USERNAME, NICKNAME, TOTAL_SCORE
        );

        repository.saveUserInfo(old);

        User updated = new User(
                TG_ID,
                "@newUsername",
                "newNickname",
                TOTAL_SCORE + 10
        );

        updated.becomeAdmin();

        repository.updateUserInfo(updated);

        entityManager.flush();
        entityManager.clear();

        User stored =
                repository.findUserByTelegramId(TG_ID).orElseThrow();

        assertEquals(TG_ID, stored.telegramId);
        assertEquals("@newUsername", stored.getUsername());
        assertEquals("newNickname", stored.getNickname());
        assertEquals(TOTAL_SCORE + 10, stored.getTotalScore());
        assertTrue(stored.isUserAdmin());
    }

    @DisplayName("Ошибка обновления null пользователя")
    @Test
    void updateNullUser() {
        assertThrows(
                IllegalArgumentException.class,
                () -> repository.updateUserInfo(null)
        );
    }

    @DisplayName("Ошибка обновления отсутствующего пользователя")
    @Test
    void updateNonExistingUser() {
        User user = new User(
                TG_ID, USERNAME, NICKNAME, TOTAL_SCORE
        );

        assertThrows(
                NoSuchElementException.class,
                () -> repository.updateUserInfo(user)
        );
    }

    @DisplayName("Обновление не изменяет переданный объект пользователя")
    @Test
    void updateDoesNotMutatePassedObject() {
        User old = new User(
                TG_ID, USERNAME, NICKNAME, TOTAL_SCORE
        );

        repository.saveUserInfo(old);

        User updated = new User(
                TG_ID,
                "@newUsername",
                "newNickname",
                TOTAL_SCORE + 10
        );

        repository.updateUserInfo(updated);

        assertEquals("@newUsername", updated.getUsername());
        assertEquals("newNickname", updated.getNickname());
        assertEquals(TOTAL_SCORE + 10, updated.getTotalScore());

        assertEquals(USERNAME, old.getUsername());
        assertEquals(NICKNAME, old.getNickname());
        assertEquals(TOTAL_SCORE, old.getTotalScore());
    }

    @DisplayName("Изменение найденного пользователя не меняет данные в БД")
    @Test
    void changeFoundUserDoesNotChangeDatabase() {
        User user = new User(
                TG_ID, USERNAME, NICKNAME, TOTAL_SCORE
        );

        repository.saveUserInfo(user);

        User found =
                repository.findUserByTelegramId(TG_ID).orElseThrow();

        found.setNickname("new nickname");
        found.setUsername("@newUsername");
        found.updateTotalScore(TOTAL_SCORE + 10);
        found.becomeAdmin();

        User foundAgain =
                repository.findUserByTelegramId(TG_ID).orElseThrow();

        assertEquals(NICKNAME, foundAgain.getNickname());
        assertEquals(USERNAME, foundAgain.getUsername());
        assertEquals(TOTAL_SCORE, foundAgain.getTotalScore());
        assertTrue(foundAgain.isUserNormalPlayer());
    }

    @DisplayName("Таблица лидеров сортируется по убыванию очков")
    @Test
    void findTopTenSortsByScoreDescending() {
        repository.saveUserInfo(new User(11L, "@a", "Alice", 100));
        repository.saveUserInfo(new User(22L, "@b", "Bob", 300));
        repository.saveUserInfo(new User(33L, "@c", "Robin", 200));

        List<LeaderboardEntry> result = repository.findTopTen();

        assertEquals(300, result.get(0).score());
        assertEquals(200, result.get(1).score());
        assertEquals(100, result.get(2).score());
    }

    @DisplayName("Места в таблице начинаются с первого")
    @Test
    void findTopTenRanksStartFromOne() {
        repository.saveUserInfo(new User(11L, "@a", "Alice", 100));
        repository.saveUserInfo(new User(22L, "@b", "Bob", 300));

        List<LeaderboardEntry> result = repository.findTopTen();

        assertEquals(1, result.get(0).place());
        assertEquals(2, result.get(1).place());
    }

    @DisplayName("Таблица лидеров ограничена десятью игроками")
    @Test
    void findTopTenReturnsMaximumTenPlayers() {
        for (long i = 1; i <= 15; i++) {
            repository.saveUserInfo(
                    new User(i, "@user" + i, "User" + i, (int) i * 10)
            );
        }

        List<LeaderboardEntry> result = repository.findTopTen();

        assertEquals(10, result.size());
    }

    @DisplayName("Пустая база данных возвращает пустую таблицу лидеров")
    @Test
    void findTopTenEmptyDatabase() {
        assertTrue(repository.findTopTen().isEmpty());
    }

    @DisplayName("При одинаковом количестве очков сортировка идёт по Telegram ID")
    @Test
    void findTopTenSortsByTelegramIdWhenScoresEqual() {
        repository.saveUserInfo(new User(33L, "@c", "Charlie", 100));
        repository.saveUserInfo(new User(11L, "@a", "Alice", 100));
        repository.saveUserInfo(new User(22L, "@b", "Bob", 100));

        List<LeaderboardEntry> result = repository.findTopTen();

        assertEquals("Alice", result.get(0).nickname());
        assertEquals("Bob", result.get(1).nickname());
        assertEquals("Charlie", result.get(2).nickname());
    }

    @DisplayName("Поиск ближайших игроков существующего пользователя")
    @Test
    void findUserAndClosestExistingUser() {
        repository.saveUserInfo(new User(11L, "@a", "Alice", 100));
        repository.saveUserInfo(new User(33L, "@c", "Robin", 200));
        repository.saveUserInfo(new User(22L, "@b", "Bob", 300));

        List<LeaderboardEntry> result =
                repository.findUserAndClosest(33);

        assertEquals(3, result.size());

        assertEquals("Bob", result.get(0).nickname());
        assertEquals("Robin", result.get(1).nickname());
        assertEquals("Alice", result.get(2).nickname());

        assertEquals(1, result.get(0).place());
        assertEquals(2, result.get(1).place());
        assertEquals(3, result.get(2).place());
    }

    @DisplayName("Поиск ближайших игроков отсутствующего пользователя")
    @Test
    void findUserAndClosestNonExistingUser() {
        assertTrue(
                repository.findUserAndClosest(TG_ID).isEmpty()
        );
    }

    @DisplayName("Поиск ближайших игроков пользователя на первом месте")
    @Test
    void findUserAndClosestFirstUser() {
        repository.saveUserInfo(new User(11L, "@a", "Alice", 100));
        repository.saveUserInfo(new User(33L, "@c", "Robin", 200));
        repository.saveUserInfo(new User(22L, "@b", "Bob", 300));

        List<LeaderboardEntry> result =
                repository.findUserAndClosest(22);

        assertEquals(2, result.size());
        assertEquals("Bob", result.get(0).nickname());
        assertEquals("Robin", result.get(1).nickname());
    }

    @DisplayName("Поиск ближайших игроков пользователя на последнем месте")
    @Test
    void findUserAndClosestLastUser() {
        repository.saveUserInfo(new User(11L, "@a", "Alice", 100));
        repository.saveUserInfo(new User(33L, "@c", "Robin", 200));
        repository.saveUserInfo(new User(22L, "@b", "Bob", 300));

        List<LeaderboardEntry> result =
                repository.findUserAndClosest(11L);

        assertEquals(2, result.size());
        assertEquals("Robin", result.get(0).nickname());
        assertEquals("Alice", result.get(1).nickname());
    }

    @DisplayName("Ошибка поиска ближайших игроков с отрицательным ID")
    @Test
    void findUserAndClosestNegativeTelegramId() {
        assertThrows(
                IllegalArgumentException.class,
                () -> repository.findUserAndClosest(-1)
        );
    }

    @DisplayName("Ошибка поиска ближайших игроков с нулевым ID")
    @Test
    void findUserAndClosestZeroTelegramId() {
        assertThrows(
                IllegalArgumentException.class,
                () -> repository.findUserAndClosest(0)
        );
    }

    @DisplayName("findUserByTelegramId не находит архивного пользователя")
    @Test
    void findUserByTelegramId_archivedUserIsTreatedAsAbsent() {
        UserEntity archived = new UserEntity(TG_ID);
        archived.archive(LocalDateTime.now());
        springDataRepo.save(archived);

        assertTrue(repository.findUserByTelegramId(TG_ID).isEmpty());
    }

    @DisplayName("saveUserInfo для telegramId архивного пользователя удаляет старые данные и создаёт нового")
    @Test
    void saveUserInfo_replacesArchivedUser() {
        UserEntity archived = new UserEntity(TG_ID);
        archived.setNickname("Old nickname");
        archived.setTotalScore(999);
        archived.archive(LocalDateTime.now());
        long archivedId = springDataRepo.save(archived).getId();

        User freshUser = new User(TG_ID, USERNAME, NICKNAME, TOTAL_SCORE);
        repository.saveUserInfo(freshUser);

        entityManager.flush();
        entityManager.clear();

        assertTrue(springDataRepo.findById(archivedId).isEmpty());

        User found = repository.findUserByTelegramId(TG_ID).orElseThrow();
        assertEquals(USERNAME, found.getUsername());
        assertEquals(NICKNAME, found.getNickname());
        assertEquals(TOTAL_SCORE, found.getTotalScore());
        assertEquals(1, springDataRepo.findAll().size());
    }

    @DisplayName("saveUserInfo для telegramId активного пользователя всё ещё бросает исключение")
    @Test
    void saveUserInfo_stillRejectsExistingActiveUser() {
        User user = new User(TG_ID, USERNAME, NICKNAME, TOTAL_SCORE);
        repository.saveUserInfo(user);

        assertThrows(
                IllegalStateException.class,
                () -> repository.saveUserInfo(user)
        );
    }
}
