package best_quizbot.infrastructure.persistence.repository;

import best_quizbot.domain.AdminSession;
import best_quizbot.infrastructure.persistence.entity.UserEntity;
import best_quizbot.infrastructure.persistence.mapper.AdminSessionMapper;
import best_quizbot.infrastructure.persistence.repository.springdata.SpringDataAdminSessionRepository;
import best_quizbot.infrastructure.persistence.repository.springdata.SpringDataUserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest
@ActiveProfiles("test")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({JpaAdminSessionRepository.class, AdminSessionMapper.class})
class JpaAdminSessionRepositoryTest {

    private final long TELEGRAM_ID = 123456789L;

    @Autowired
    private JpaAdminSessionRepository repository;

    @Autowired
    private SpringDataAdminSessionRepository springDataRepo;

    @Autowired
    private SpringDataUserRepository userRepository;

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

    @Test
    void createSessionNoUserWithThatSessionId() {
        AdminSession admin = new AdminSession("nonexistentToken", adminUser.getId() + 1, LocalDateTime.now());
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> repository.createSession(admin));
        assertEquals("User does not found by userId", exception.getMessage());
    }

    @Test
    void createSessionSucsess(){
        AdminSession admin = new AdminSession("existentToken", adminUser.getId(), LocalDateTime.now());
        repository.createSession(admin);
        assertNotNull(springDataRepo.findByToken("existentToken"));
        assertEquals(admin.token, springDataRepo.findByToken("existentToken").get().getToken());
        assertEquals(admin.userId, springDataRepo.findByToken("existentToken").get().getUser().getId());
        assertEquals(admin.expiresAt, springDataRepo.findByToken("existentToken").get().getExpiresAt());
    }

    @DisplayName("findByToken возвращает сессию, созданную через createSession")
    @Test
    void findByToken_returnsCreatedSession() {
        LocalDateTime expiresAt = LocalDateTime.of(2026, 1, 1, 12, 0);
        AdminSession admin = new AdminSession("existentToken", adminUser.getId(), expiresAt);
        repository.createSession(admin);

        Optional<AdminSession> found = repository.findByToken("existentToken");

        assertTrue(found.isPresent());
        assertEquals(admin.token, found.get().token);
        assertEquals(admin.userId, found.get().userId);
        assertEquals(expiresAt, found.get().expiresAt);
    }

    @DisplayName("findByToken возвращает Optional.empty(), если сессии с таким токеном нет")
    @Test
    void findByToken_returnsEmptyForUnknownToken() {
        Optional<AdminSession> found = repository.findByToken("unknownToken");

        assertTrue(found.isEmpty());
    }

    @DisplayName("extendSession сдвигает expiresAt вперёд и сохраняет это в БД")
    @Test
    void extendSession_updatesExpiresAt() {
        LocalDateTime initialExpiresAt = LocalDateTime.of(2026, 1, 1, 12, 0);
        repository.createSession(new AdminSession("existentToken", adminUser.getId(), initialExpiresAt));

        LocalDateTime newExpiresAt = LocalDateTime.of(2026, 1, 1, 12, 30);
        repository.extendSession("existentToken", newExpiresAt);

        Optional<AdminSession> found = repository.findByToken("existentToken");
        assertTrue(found.isPresent());
        assertEquals(newExpiresAt, found.get().expiresAt);
    }

    @DisplayName("extendSession выбрасывает исключение, если сессии с таким токеном нет")
    @Test
    void extendSession_throwsForUnknownToken() {
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> repository.extendSession("unknownToken", LocalDateTime.now()));

        assertEquals("No session with such token", exception.getMessage());
    }

    @DisplayName("deleteSession удаляет существующую сессию")
    @Test
    void deleteSessionExistentToken() {
        repository.createSession(new AdminSession("existentToken", adminUser.getId(), LocalDateTime.of(2026, 1, 1, 12, 0)));

        repository.deleteSession("existentToken");

        assertTrue(repository.findByToken("existentToken").isEmpty());
    }

    @DisplayName("deleteSession не бросает исключение для несуществующего токена (идемпотентно)")
    @Test
    void deleteSessionNonExistentToken() {
        assertDoesNotThrow(() -> repository.deleteSession("nonexistentToken"));
    }

}