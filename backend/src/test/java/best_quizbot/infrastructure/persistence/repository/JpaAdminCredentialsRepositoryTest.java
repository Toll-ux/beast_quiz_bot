package best_quizbot.infrastructure.persistence.repository;

import best_quizbot.domain.AdminCredentials;
import best_quizbot.infrastructure.persistence.entity.UserEntity;
import best_quizbot.infrastructure.persistence.repository.springdata.SpringDataAdminCredentialsRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest
@ActiveProfiles("test")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({JpaAdminCredentialsRepository.class})
class JpaAdminCredentialsRepositoryTest {

    private final long TELEGRAM_ID = 123456789L;

    @Autowired
    private JpaAdminCredentialsRepository repository;

    @Autowired
    private SpringDataAdminCredentialsRepository springDataRepo;

    @Autowired
    private TestEntityManager entityManager;

    private UserEntity adminUser;

    @BeforeEach
    void setUp() {
        springDataRepo.deleteAll();

        adminUser = new UserEntity(TELEGRAM_ID);
        entityManager.persist(adminUser);
        entityManager.flush();

        adminUser.becomeAdmin();
        entityManager.flush();
    }

    @DisplayName("findCredentialsByTelegramId находит админа с ещё не заданным паролем")
    @Test
    void findCredentialsByTelegramIdWithoutPasswordSet() {
        Optional<AdminCredentials> found = repository.findCredentialsByTelegramId(TELEGRAM_ID);

        assertTrue(found.isPresent());
        assertEquals(adminUser.getId(), found.get().getUserId());
        assertNull(found.get().getPasswordHash());
    }

    @DisplayName("findCredentialsByTelegramId находит админа с уже заданным паролем")
    @Test
    void findCredentialsByTelegramIdWithPasswordSet() {
        String passwordHash = "hashed-password";
        repository.savePasswordHash(TELEGRAM_ID, passwordHash);

        Optional<AdminCredentials> found = repository.findCredentialsByTelegramId(TELEGRAM_ID);

        assertTrue(found.isPresent());
        assertEquals(passwordHash, found.get().getPasswordHash());
    }

    @DisplayName("findCredentialsByTelegramId возвращает Optional.empty(), если юзера с таким telegramId нет")
    @Test
    void findCredentialsByTelegramIdUnknownTelegramId() {
        Optional<AdminCredentials> found = repository.findCredentialsByTelegramId(TELEGRAM_ID + 1);
        assertTrue(found.isEmpty());
    }

    @DisplayName("findCredentialsByTelegramId возвращает Optional.empty(), если юзер есть, но не админ")
    @Test
    void findCredentialsByTelegramIdNotAdmin() {
        long normalUserTelegramId = TELEGRAM_ID + 2;
        entityManager.persist(new UserEntity(normalUserTelegramId));
        entityManager.flush();

        Optional<AdminCredentials> found = repository.findCredentialsByTelegramId(normalUserTelegramId);

        assertTrue(found.isEmpty());
    }

    @DisplayName("savePasswordHash сохраняет хеш, и его можно перечитать после реальной перезагрузки из БД")
    @Test
    void savePasswordHashSuccess() {
        String passwordHash = "hashed-password";

        repository.savePasswordHash(TELEGRAM_ID, passwordHash);
        entityManager.flush();
        entityManager.clear();

        AdminCredentials reloaded = repository.findCredentialsByTelegramId(TELEGRAM_ID).orElseThrow();
        assertEquals(passwordHash, reloaded.getPasswordHash());
    }

    @DisplayName("savePasswordHash выбрасывает исключение, если юзера с таким telegramId нет")
    @Test
    void savePasswordHashUnknownTelegramId() {
        long unknownTelegramId = TELEGRAM_ID + 1;

        IllegalArgumentException exp = assertThrows(IllegalArgumentException.class,
                () -> repository.savePasswordHash(unknownTelegramId, "hash"));

        assertEquals("User not found with telegramId: " + unknownTelegramId, exp.getMessage());
    }

    @DisplayName("savePasswordHash выбрасывает исключение, если юзер есть, но не админ")
    @Test
    void savePasswordHashNotAdmin() {
        long normalUserTelegramId = TELEGRAM_ID + 3;
        entityManager.persist(new UserEntity(normalUserTelegramId));
        entityManager.flush();

        IllegalArgumentException exp = assertThrows(IllegalArgumentException.class,
                () -> repository.savePasswordHash(normalUserTelegramId, "hash"));

        assertEquals("Admin credentials not found for telegramId: " + normalUserTelegramId, exp.getMessage());
    }
}
